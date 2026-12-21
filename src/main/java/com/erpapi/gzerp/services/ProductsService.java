package com.erpapi.gzerp.services;

import com.erpapi.gzerp.dto.categories.CategoryByProductProjection;
import com.erpapi.gzerp.dto.categories.CategoryRequestDto;
import com.erpapi.gzerp.dto.categories.CategoryResponseDto;
import com.erpapi.gzerp.dto.categories.CategorySummaryDto;
import com.erpapi.gzerp.dto.Products.*;
import com.erpapi.gzerp.dto.Products.MarketplaceListing.ListingCountProjectionDto;
import com.erpapi.gzerp.enums.CategoryType;
import com.erpapi.gzerp.enums.Marketplace;
import com.erpapi.gzerp.enums.ProductStatus;
import com.erpapi.gzerp.enums.StockFilter;
import com.erpapi.gzerp.exceptions.*;
import com.erpapi.gzerp.models.Categories;
import com.erpapi.gzerp.models.MarketplaceListing;
import com.erpapi.gzerp.models.Products;
import com.erpapi.gzerp.models.Tenants;
import com.erpapi.gzerp.repositories.*;
import com.erpapi.gzerp.security.TenantContext;
import jakarta.persistence.criteria.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ProductsService {

    private final ProductsRepo productsRepo;
    private final TenantsRepo tenantsRepo;
    private final MarketplaceListingRepo listingRepo;
    private final CategoryRepo categoryRepo;
    private final PythonService pythonService;


    public ProductsService(ProductsRepo productsRepo, TenantsRepo tenantsRepo, MarketplaceListingRepo listingRepo, CategoryRepo categoryRepo,PythonService pythonService) {
        this.productsRepo = productsRepo;
        this.tenantsRepo = tenantsRepo;
        this.listingRepo = listingRepo;
        this.categoryRepo = categoryRepo;
        this.pythonService = pythonService;
    }


    public ProductPageResponseDto getProductsPage(Pageable pageable, ProductFilterDto filterDto) {

        Long tenantId = TenantContext.required();

        List<Long> categoryIdsInternal =
                (filterDto.categoryIds() == null || filterDto.categoryIds().isEmpty())
                        ? List.of()
                        : categoryRepo.findIdsByPublicIdsAndTenantId(filterDto.categoryIds(), tenantId);

        Specification<Products> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("tenant").get("id"), tenantId));
            predicates.add(cb.isTrue(root.get("active")));


            if (filterDto.searchTerm() != null && !filterDto.searchTerm().isBlank()){
                String term = "%" + filterDto.searchTerm().toLowerCase() + "%";

                Predicate searchText = cb.or(
                        cb.like(cb.lower(root.get("name")),term),
                        cb.like(cb.lower(root.get("sku")), term)
                );


                List<Marketplace> enumsCompatible = Arrays.stream(Marketplace.values())
                        .filter(m -> m.name().toLowerCase().contains(filterDto.searchTerm().toLowerCase())).toList();


                if (!enumsCompatible.isEmpty()){
                    Predicate marketplaceMatch = existsListing(root, query, cb, enumsCompatible);
                    searchText = cb.or(searchText,marketplaceMatch);
                }
                predicates.add(searchText);
            }

            if (filterDto.hasListings() != null){
                Predicate exists = existsListing(root,query,cb,List.of());
                predicates.add(filterDto.hasListings() ? exists : cb.not(exists));
            }

            if (filterDto.marketplace() != null){
                predicates.add(existsListing(root,query,cb,List.of(filterDto.marketplace())));
            }

            if (filterDto.stock() != null){

                if (filterDto.stock() == StockFilter.LOW){
                    predicates.add(cb.lessThanOrEqualTo(
                            root.get("stock"),
                            root.get("minStock")
                    ));
                    predicates.add(cb.greaterThan(root.get("stock"), 0));
                }

                if (filterDto.stock() == StockFilter.OUT){
                    predicates.add(cb.lessThanOrEqualTo(root.get("stock"),0));
                }
                if (filterDto.stock() == StockFilter.NORMAL){
                    predicates.add(cb.greaterThan(root.get("stock"), root.get("minStock")));
                }
            }

            boolean hasCategory = filterDto.categoryIds() != null && !filterDto.categoryIds().isEmpty();

            if (hasCategory) {
                if (!categoryIdsInternal.isEmpty()) {
                    predicates.add(existsCategory(root, query, cb, categoryIdsInternal));

                } else {
                        predicates.add(existsCategory(root,query,cb,List.of()));
                    }
                }

            return cb.and(predicates.toArray(new Predicate[0]));

        };

        Page<Products> page = productsRepo.findAll(spec,pageable);

        if (page.isEmpty()){
            return new ProductPageResponseDto(
                    new ArrayList<>(),
                    page.getNumber(),
                    page.getTotalPages(),
                    page.getTotalElements(),
                    page.getSize(),
                    false
            );

        }

        List<Long> productsIds = page.getContent().stream().map(Products::getId).toList();

        List<ListingCountProjectionDto> rawCounts = listingRepo.countListingsByProductIds(productsIds);

        Map<Long, Map<String, Long>> countsByProductId = new HashMap<>(); // Formato { 1: {{Shopee: 1}, {Mercado_livre: 2}}

        for (ListingCountProjectionDto row : rawCounts) {
            countsByProductId.computeIfAbsent(row.getProductId(), k -> new HashMap<>())
                    .put(row.getMarketplace(), row.getTotal());
            }

        List<CategoryByProductProjection> rawCategories = categoryRepo.findCategoriesByProductIds(productsIds);

        Map<Long, List<CategorySummaryDto>> categoriesByProductId = new HashMap<>();

        for (CategoryByProductProjection row : rawCategories) {
            categoriesByProductId
                    .computeIfAbsent(row.getProductId(), k -> new ArrayList<>())
                    .add(new CategorySummaryDto(
                            UUID.fromString(row.getPublicId()),
                            row.getName(),
                            row.getType()
                    ));
        }

        List<ProductResponseDto> dtos = page.getContent().stream()
                .map(product -> {
                    Map<String, Long> productsCounts = countsByProductId.getOrDefault(product.getId(), new HashMap<>());
                    return mapResponseDtoToProduct(product,productsCounts,categoriesByProductId.getOrDefault(product.getId(), List.of()));
                }).toList();

        return new ProductPageResponseDto(
                dtos,
                page.getNumber(),
                page.getTotalPages(),
                page.getTotalElements(),
                page.getSize(),
                page.hasNext()
        );
    }

    @Transactional
    public CategoryResponseDto createCategory(CategoryRequestDto dto){
        Long tenantId = TenantContext.required();

        if (categoryRepo.countAllByTenant_IdAndActiveTrue(tenantId) >= 100 )  {
            throw new InvalidCategoryException("Quantity Limit Exceeded");

        }


        if (dto.name().isBlank()) {
            throw new InvalidCategoryException("Name cannot be empty");
        }
        if (categoryRepo.existsByNameAndTenant_Id(dto.name(), tenantId)) {
            throw new InvalidCategoryException("Category already exists.");
        }

        Categories newCategory = new Categories();

        newCategory.setActive(true);
        newCategory.setName(dto.name());
        newCategory.setPublicId(UUID.randomUUID());
        newCategory.setCategoryType(dto.type());
        newCategory.setTenant(tenantsRepo.getReferenceById(tenantId));

        Categories savedCategory = categoryRepo.save(newCategory);

        return new CategoryResponseDto(
                savedCategory.getName(),
                savedCategory.getPublicId(),
                savedCategory.getCategoryType()
        );
    }

    public List<CategoryResponseDto> getCategories(CategoryType type){
        Long tenantId = TenantContext.required();

        if (type != null){
            return categoryRepo.findAllByActiveTrueAndTenant_IdAndCategoryTypeOrderByName(tenantId,type).stream().map(
                    cat -> new CategoryResponseDto(
                            cat.getName(),
                            cat.getPublicId(),
                            cat.getCategoryType()
                    )
            ).toList();
        }


        return categoryRepo.findAllByActiveTrueAndTenant_IdOrderByNameAsc(tenantId).stream().map(
                cat -> new CategoryResponseDto(
                        cat.getName(),
                        cat.getPublicId(),
                        cat.getCategoryType()
                )).toList();

    }

    @Transactional
    public ProductResponseDto updateProductRequest(ProductUpdateDto dto, UUID publicId){

        Long tenantId = TenantContext.required();
        Products actualProduct = productsRepo.findByPublicIdAndTenant_IdAndActiveTrue(publicId,tenantId).orElseThrow(
                () -> new UnknownProductException("Product not found for Update, please enter a valid one.")
        );

        if (!publicId.equals(dto.getPublicId())){
            throw new PublicIdMismatchException("");
        }

        actualProduct = updateProductLogic(actualProduct,dto,tenantId);

        try {
            actualProduct = productsRepo.saveAndFlush(actualProduct);
        } catch (DataIntegrityViolationException exception){
            throw new InvalidProductException("Product Name or Sku already in use, please use another one");
        }

        return mapResponseDtoToProductBatch(List.of(actualProduct)).getFirst();
    }

    @Transactional
    public void softDeleteProduct(UUID publicId){

        Long tenantId = TenantContext.required();

        Products product = productsRepo.findByPublicIdAndTenant_IdAndActiveTrue(publicId,tenantId).orElseThrow(
                () -> new EntityNotFoundException("Product")
        );

        product.setActive(false);

        listingRepo.deactivateByProductPublicid(product.getPublicId());
        productsRepo.save(product);



    }

    @Transactional
    public ProductResponseDto createProduct(ProductRegisterDto dto){

        Long tenantId = TenantContext.required();

        Tenants tenant = tenantsRepo.findById(tenantId).orElseThrow(() -> new TenantNotFoundException(tenantId + ""));

        verifyUse(dto,tenant.getId());

        Products newProduct = new Products();

        newProduct.setTenant(tenant);
        newProduct.setPublicId(UUID.randomUUID());
        newProduct.setStatus(ProductStatus.ACTIVE);
        newProduct.setActive(true);
        newProduct.setImageUrl(dto.getImageUrl() == null || dto.getImageUrl().isBlank() ? null : dto.getImageUrl());
        newProduct.setName(dto.getName().trim());
        newProduct.setSku(dto.getSku() == null || dto.getSku().isBlank()? generateRandomSku(newProduct) : dto.getSku().trim());
        newProduct.setStock(dto.getStock());
        LocalDateTime now = LocalDateTime.now();
        newProduct.setCreatedAt(now);
        newProduct.setUpdatedAt(now);
        newProduct.setMinStock(dto.getMinStock() == null ? 20 :dto.getMinStock());
        newProduct.setCostPrice(dto.getCostPrice());
        newProduct.setBaseSellPrice(dto.getBaseSellPrice());
        newProduct.setSales(0);
        newProduct.setEanGtin(dto.getEanGtin());
        newProduct.setDescription(dto.getDescription() == null || dto.getDescription().isBlank() ? null : dto.getDescription().trim());
        newProduct.setWeigth(dto.getWeigth());
        newProduct.setPackageLengthMM(dto.getPackageLengthMM());
        newProduct.setPackageWidthMM(dto.getPackageWidthMM());
        newProduct.setPackageHeightMM(dto.getPackageHeightMM());
        newProduct.setPricingMode(dto.getPricingMode());
        newProduct.setTargetMarginPercent(dto.getTargetMarginPercent());
        newProduct.setTargetProfitAmount(dto.getTargetProfitAmount());
        newProduct.setMinPrice(dto.getMinPrice());
        newProduct.setMaxPrice(dto.getMaxPrice());
        newProduct.setAutoPricing(dto.getAutoPricing());

        List<UUID> requested = dto.getCategoryIds().stream().distinct().toList();

        List<Categories> resolvedCategories = categoryRepo.findAllByActiveTrueAndTenant_IdAndPublicIdIn(tenantId,dto.getCategoryIds());

        if (resolvedCategories.size() != requested.size()) {
            Set<UUID> found = resolvedCategories.stream().map(Categories::getPublicId).collect(Collectors.toSet());

            List<UUID> missing = dto.getCategoryIds().stream()
                    .filter(id -> !found.contains(id))
                    .toList();

            throw new InvalidCategoryException("Categories invalid or inactive: " + missing);
        }

        newProduct.setCategories(new HashSet<>(resolvedCategories));


        try {
            newProduct = productsRepo.saveAndFlush(newProduct);
        } catch (DataIntegrityViolationException exception){
            throw new InvalidProductException("Product Name or Sku already in use, please use another one");
        }

        return mapResponseDtoToProduct(newProduct,Map.of(),
                newProduct.getCategories().stream().map(category -> new CategorySummaryDto(category.getPublicId(), category.getName(),category.getCategoryType()))
                .toList());
    }

    @Transactional
    public void updateStatus(List<ProductStatusRequestDto> list){
        Long tenantId = TenantContext.required();

        boolean haveNull = list.stream().anyMatch(Objects::isNull);

        if (haveNull || list.size() > 200 ){
            throw new NoArgumentException("Failed to update Status, no items found");
        }

        if (list.isEmpty()){
            throw new EntityNotFoundException("Products in list");
        }

        Map<UUID,ProductStatusRequestDto> dtoByPublicID = list.stream()
                .collect(Collectors.toMap(
                        ProductStatusRequestDto::publicId,
                        Function.identity(),
                        (a,b)-> b));

        List<UUID> publicIds = new ArrayList<>(dtoByPublicID.keySet());

        List<Products> products = productsRepo.findAllByTenant_IdAndActiveTrueAndPublicIdIn(tenantId,publicIds);

        if (products.size() != publicIds.size()) {
            Set<UUID> found = products.stream()
                    .map(product -> {
                        return product.getPublicId();
                    }).collect(Collectors.toSet());

            List<UUID> notFound = publicIds.stream().filter(id -> !found.contains(id)).toList();

            throw new EntityNotFoundException("Products not found: " + notFound);
        }

        for(Products prod : products){
            ProductStatusRequestDto dto = dtoByPublicID.get(prod.getPublicId());
            prod.setStatus(dto.status());
        }

        productsRepo.saveAll(products);
    }

    public ProductResponseDto getProductInfo(UUID publicId){
        Long tenantid = TenantContext.required();

        Products product = productsRepo.findByPublicIdAndTenant_IdAndActiveTrue(publicId,tenantid).orElseThrow(
                () -> new EntityNotFoundException("Product"));

        return mapResponseDtoToProductBatch(List.of(product)).getFirst();
    }

    @Transactional
    public List<ProductResponseDto> updateProductsBulk(List<ProductUpdateDto> dtos){
        Long tenantId = TenantContext.required();

        boolean haveNull = dtos.stream().anyMatch(Objects::isNull);

        if (haveNull){
            throw new NoArgumentException("Malformed list.");
        }

        if (dtos.isEmpty()){
            throw new NoArgumentException("Failed to update Products, no items found");
        }

        if (dtos.size() > 200){
            throw new IllegalArgumentException("Too many items, max: 200, get: " + dtos.size());
        }

        List<UUID> publicIdList = dtos.stream().map(dto-> {
            return dto.getPublicId();
        }).toList();

        List<Products> productsList = productsRepo.findAllByTenant_IdAndActiveTrueAndPublicIdIn(tenantId,publicIdList);


        Map<UUID,Products> productsMapByPublicId = productsList.stream()
                .collect(Collectors.toMap(Products::getPublicId,Function.identity(),(a,b) -> b));

        List<UUID> missing = publicIdList.stream().filter(List -> !productsMapByPublicId.containsKey(List) ).toList();

        if (!missing.isEmpty()){
            throw new NoArgumentException("Items not found: " + missing);
        }

        List<Products> updatedProducts = new ArrayList<>();

        for (ProductUpdateDto dto: dtos){
            Products actualProduct = productsMapByPublicId.get(dto.getPublicId());
            updateProductLogic(actualProduct,dto,tenantId);

            updatedProducts.add(actualProduct);
        }

        try {
            productsRepo.saveAllAndFlush(updatedProducts);
        } catch (DataIntegrityViolationException ex){
            throw new InvalidProductException("Product Name or Sku already in use, please use another one");
        }

        return mapResponseDtoToProductBatch(updatedProducts);

    }

    @Transactional
    public void deleteProductsBulk(List<UUID> publicIds){

        Long tenantId = TenantContext.required();
        if (publicIds.isEmpty()){
            throw new NoArgumentException("Empty list not accepted");
        }
        boolean hasNull = publicIds.stream().anyMatch(Objects::isNull);
        if (hasNull){
            throw new IllegalArgumentException("Invalid List");
        }
        if (publicIds.size() > 200){
            throw new IllegalArgumentException("Illegal list size, max = 200, get = "+ publicIds.size());
        }

        List<Products> products = productsRepo.findAllByTenant_IdAndActiveTrueAndPublicIdIn(tenantId,publicIds);

        List<UUID> notFound = publicIds.stream().filter(id -> products.stream()
                .noneMatch(p -> p.getPublicId().equals(id))).toList();

        if (!notFound.isEmpty()){
            throw new NoArgumentException("Products not found: " + notFound);
        }

        List<UUID> publicIdsOfProducts = products.stream().map(Products::getPublicId).toList();

        int listings = listingRepo.deactivateByProductPublicIdInList(publicIdsOfProducts);

        List<Long> productIds = products.stream().map(Products::getId).toList();

        productsRepo.deactivateByTenant_IdAndActiveTrueAndIdIn(productIds,tenantId);
    }

    public void publishSync(MarketplaceSyncRequest requestDto, UUID marketplaceTokenPublicId){
        pythonService.publishSync(requestDto,marketplaceTokenPublicId);
    }








//    UTILS

    private void verifyUse(ProductRegisterDto dto, Long tenantId){

        String sku = dto.getSku() == null ? null : dto.getSku().trim();
        String name = dto.getName() == null ? null : dto.getName().trim();

        if (sku != null && productsRepo.existsBySkuAndTenantId(sku, tenantId)){
            throw new InvalidProductException("Product Sku already in use, please use another one.");
        }
        if (name != null && productsRepo.existsByNameAndTenantId(name,tenantId)){
            throw  new InvalidProductException("Product Name already in use, please use another one.");
        }
    }

    private Predicate existsCategory(Root<Products> root,
                                     CriteriaQuery<?> query,
                                     CriteriaBuilder cb,
                                     Collection<Long> categoryIds) {

        Subquery<Long> sub = query.subquery(Long.class);
        Root<Products> subRoot = sub.from(Products.class);
        Join<Products, Categories> catJoin = subRoot.join("categories", JoinType.INNER);

        sub.select(subRoot.get("id"))
                .where(
                        cb.equal(subRoot, root),
                        catJoin.get("id").in(categoryIds)
                );

        return cb.exists(sub);
    }

    private Predicate existsListing(Root<Products> root,
                                    CriteriaQuery<?> query,
                                    CriteriaBuilder cb,
                                    Collection<Marketplace> marketplaces){

        Subquery<Long> sub = query.subquery(Long.class);

        Root<MarketplaceListing> subRoot = sub.from(MarketplaceListing.class);

        sub.select(subRoot.get("id"));

        Predicate correlation = cb.equal(subRoot.get("product"),root);
        Predicate isActive =cb.isTrue(subRoot.get("active"));

        Predicate predicate = cb.and(correlation,isActive);

        if (marketplaces != null && !marketplaces.isEmpty()) {
            Predicate marketplaceFilter = subRoot.get("marketplace").in(marketplaces);
            predicate = cb.and(predicate, marketplaceFilter);
        }

        sub.where(predicate);

        return cb.exists(sub);
    }

    private String generateRandomSku(Products product){

        String firstName = product.getName().trim().split("\\s+")[0];
        if (firstName.length() > 43){
            firstName = firstName.substring(0,43);
        }

        String randomChars = UUID.randomUUID().toString().substring(0,6);

        return firstName + "-" + randomChars;

    }

    private Products updateProductLogic(Products actualProduct, ProductUpdateDto dto, Long tenantId){

        if (dto.getStatus() != null && !dto.getStatus().name().isBlank()){
            actualProduct.setStatus(dto.getStatus());
        }

        if (dto.getName() != null && !dto.getName().isBlank()){
            String name = dto.getName().replaceAll("\\s+", " ").trim();
            actualProduct.setName(name);
        }

        if (dto.getSku() != null) {
            if (dto.getSku().isBlank()){
                actualProduct.setSku(generateRandomSku(actualProduct));
            }else {
                actualProduct.setSku(dto.getSku().replaceAll("\\s+", "").trim());
            }
        }

        if (dto.getBaseSellPrice() != null){
            actualProduct.setBaseSellPrice(dto.getBaseSellPrice());
        }

        if (dto.getCategoryIds() != null){
            if (dto.getCategoryIds().isEmpty()){
                actualProduct.getCategories().clear();
            }else {
                List<UUID> requested = dto.getCategoryIds().stream().distinct().toList();

                List<Categories> resolvedCategories = categoryRepo.findAllByActiveTrueAndTenant_IdAndPublicIdIn(tenantId,dto.getCategoryIds());

                if (resolvedCategories.size() != requested.size()){
                    Set<UUID> found = resolvedCategories.stream().map(Categories::getPublicId).collect(Collectors.toSet());

                    List<UUID> missing = dto.getCategoryIds().stream()
                            .filter(id -> !found.contains(id))
                            .toList();

                    throw new InvalidCategoryException("Categories invalid or inactive: " + missing);
                }

                actualProduct.getCategories().clear();
                actualProduct.getCategories().addAll(resolvedCategories);
            }
        }

        if (dto.getImageUrl() != null){
            String j = dto.getImageUrl();
            actualProduct.setImageUrl( j.isBlank()? null : j );
        }

        if (dto.getCostPrice() != null){
            actualProduct.setCostPrice(dto.getCostPrice());
        }

        if (dto.getMinStock() != null){
            actualProduct.setMinStock(dto.getMinStock());
        }

        if (dto.getStock() != null){
            actualProduct.setStock(dto.getStock());
        }

        if (dto.getDescription() != null){
            actualProduct.setDescription(dto.getDescription().trim());

        }

        if (dto.getEanGtin() != null){
            actualProduct.setEanGtin(dto.getEanGtin());
        }

        if (dto.getWeigth() != null){
            actualProduct.setWeigth(dto.getWeigth());
        }

        if (dto.getPackageHeightMM() != null){
            actualProduct.setPackageHeightMM(dto.getPackageHeightMM());
        }

        if (dto.getPackageWidthMM() != null){
            actualProduct.setPackageWidthMM(dto.getPackageWidthMM());
        }

        if (dto.getPackageLengthMM() != null){
            actualProduct.setPackageLengthMM(dto.getPackageLengthMM());
        }

        if (dto.getPricingMode() != null){
            actualProduct.setPricingMode(dto.getPricingMode());
        }

        if (dto.getMinPrice() != null ){
            actualProduct.setMinPrice(dto.getMinPrice());
        }

        if (dto.getMaxPrice() != null){
            actualProduct.setMaxPrice(dto.getMaxPrice());
        }

        if (dto.getAutoPricing() != null ){
            actualProduct.setAutoPricing(dto.getAutoPricing());
        }

        if(dto.getTargetMarginPercent() != null){
            actualProduct.setTargetMarginPercent(dto.getTargetMarginPercent());
        }

        if (dto.getTargetProfitAmount() != null){
            actualProduct.setTargetProfitAmount(dto.getTargetProfitAmount());
        }

        return actualProduct;
    }

    private ProductResponseDto mapResponseDtoToProduct(Products actualProduct, Map<String,Long> listingCount
            , List<CategorySummaryDto> categories){

        ProductResponseDto response = new ProductResponseDto();

        response.setPublicId(actualProduct.getPublicId());
        response.setSku(actualProduct.getSku());
        response.setName(actualProduct.getName());
        response.setStock(actualProduct.getStock());
        response.setBaseSellPrice(actualProduct.getBaseSellPrice());
        response.setCostPrice(actualProduct.getCostPrice());
        response.setImageUrl(actualProduct.getImageUrl());
        response.setSales(actualProduct.getSales());
        response.setCreatedAt(actualProduct.getCreatedAt());
        response.setUpdatedAt(actualProduct.getUpdatedAt());
        response.setListingCount(listingCount);
        response.setMinStock(actualProduct.getMinStock());
        response.setCategories(categories);
        response.setStatus(actualProduct.getStatus());
        response.setEanGtin(actualProduct.getEanGtin());
        response.setDescription(actualProduct.getDescription());
        response.setWeight(actualProduct.getWeigth());
        response.setWeight(actualProduct.getWeigth());
        response.setPackageLengthMM(actualProduct.getPackageLengthMM());
        response.setPackageWidthMM(actualProduct.getPackageWidthMM());
        response.setPackageHeightMM(actualProduct.getPackageHeightMM());
        response.setPricingMode(actualProduct.getPricingMode());
        response.setTargetProfitAmount(actualProduct.getTargetProfitAmount());
        response.setTargetMarginPercent(actualProduct.getTargetMarginPercent());
        response.setPricingUpdateAt(actualProduct.getPricingUpdateAt());

        return response;
    }

    private List<ProductResponseDto> mapResponseDtoToProductBatch(List<Products> products){

        if (products.isEmpty()){
            return List.of();
        }
        List<Long> ids = products.stream().map(product ->{
            return product.getId();
        }).toList();

        Map<Long, Map<String,Long>> listingCounts = loadListingCounts(ids);
        Map<Long,List<CategorySummaryDto>> categories = loadCategories(ids);

        return products.stream().map(product -> {
            return mapResponseDtoToProduct(product,listingCounts.getOrDefault(product.getId(),Map.of())
                    ,categories.getOrDefault(product.getId(),List.of()));
        }).toList();

    }

    private Map<Long,Map<String,Long>> loadListingCounts (List<Long> productIds){
        if (productIds.isEmpty()){
            return Map.of();
        }
        return listingRepo.countListingsByProductIds(productIds).stream()
                .collect(Collectors.groupingBy(
                        ListingCountProjectionDto::getProductId,
                        Collectors.toMap(
                                ListingCountProjectionDto::getMarketplace,
                                ListingCountProjectionDto::getTotal
                        )
                ));
    }

    private Map<Long,List<CategorySummaryDto>> loadCategories (List<Long> productIds){
        if (productIds.isEmpty()){
            return Map.of();
        }
        return categoryRepo.findCategoriesByProductIds(productIds).stream()
                .collect(Collectors.groupingBy(
                        CategoryByProductProjection::getProductId,
                        Collectors.mapping(row -> new CategorySummaryDto(
                                        UUID.fromString(row.getPublicId()),
                                        row.getName(),
                                        row.getType()
                                ),
                                Collectors.toList())
                ));
    }




}

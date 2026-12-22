package com.erpapi.gzerp.services;

import com.erpapi.gzerp.dto.Products.MarketplaceSyncQueue;
import com.erpapi.gzerp.dto.Products.MarketplaceSyncRequest;
import com.erpapi.gzerp.dto.Products.MarketplaceSyncResponse;
import com.erpapi.gzerp.enums.Marketplace;
import com.erpapi.gzerp.exceptions.EntityNotFoundException;
import com.erpapi.gzerp.exceptions.InvalidCredentialsException;
import com.erpapi.gzerp.exceptions.TenantNotFoundException;
import com.erpapi.gzerp.integrations.shopee.services.ShopeeService;
import com.erpapi.gzerp.models.MarketplaceTokens;
import com.erpapi.gzerp.models.Tenants;
import com.erpapi.gzerp.repositories.MarketplacesTokensRepo;
import com.erpapi.gzerp.repositories.TenantsRepo;
import com.erpapi.gzerp.security.TenantContext;
import com.erpapi.gzerp.services.rabbitMq.PublisherService;
import com.fasterxml.jackson.core.JsonProcessingException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import com.fasterxml.jackson.databind.ObjectMapper;


@Service
public class PythonService {


    private final TenantsRepo tenantsRepo;
    @Value("${HEADER_SIGN_NAME}")
    private String HEADER_SIGN;

    @Value("${HEADER_TIME_NAME}")
    private String HEADER_TIME;

    private final MarketplacesTokensRepo marketplacesTokensRepo;
    private final ShopeeService shopeeService;

    private final String algorithm = "HmacSha256";

    private final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSS");

    private final PublisherService publisherService;

    public PythonService(ShopeeService shopeeService, MarketplacesTokensRepo marketplacesTokensRepo, PublisherService publisherService, TenantsRepo tenantsRepo) {
        this.shopeeService = shopeeService;
        this.marketplacesTokensRepo = marketplacesTokensRepo;
        this.publisherService = publisherService;
        this.tenantsRepo = tenantsRepo;
    }

    @Value("${PYTHON_SIGNATURE}")
    public String pythonSig;

    public void verifyAuthenticity(byte[] payload, String timestamp, String signature ){

        if (payload == null || timestamp == null || signature == null){

            List<String> whatIsNull = new ArrayList<>();
            if (payload == null) whatIsNull.add("Payload");
            if (timestamp == null) whatIsNull.add("Timestamp");
            if (signature == null) whatIsNull.add("Signature");

            String nullCamps = String.join("\n", whatIsNull);

            throw new InvalidCredentialsException("Invalid Python Signature: Invalid Credentials, following camps are invalid: " + nullCamps);
        }


        LocalDateTime expirationTimeAfter = LocalDateTime.now(ZoneOffset.UTC).plusMinutes(5L);

        LocalDateTime expirationTimeBefore = LocalDateTime.now(ZoneOffset.UTC).minusMinutes(5L);

        LocalDateTime time;

        try {
            time = LocalDateTime.parse(timestamp);
        }catch (DateTimeParseException ex){
            throw new InvalidCredentialsException("Invalid Python Signature: Invalid timestamp");
        }
        byte[] receivedBytes;

        try {
            receivedBytes = HexFormat.of().parseHex(signature);
        }catch (IllegalArgumentException ex ){
            throw new InvalidCredentialsException("Invalid Python Signature: Signature is not a valid Hex");
        }

        if (expirationTimeAfter.isBefore(time) || expirationTimeBefore.isAfter(time)){
            throw new InvalidCredentialsException("Invalid Python Signature: Expired Key");
        }

        byte[] trueKey = generatePassForVerify(payload, timestamp);


        if (!MessageDigest.isEqual(trueKey,receivedBytes) ){
            throw new InvalidCredentialsException("Invalid Python Signature: Invalid Key");
        }

    }

    public byte[] generatePassForVerify(byte[] payload, String timestamp) {

        try {

            ByteArrayOutputStream dataStream = new ByteArrayOutputStream();
            dataStream.write(timestamp.getBytes(StandardCharsets.UTF_8));
            dataStream.write('.');
            dataStream.write(payload);
            byte[] data = dataStream.toByteArray();

            Mac mac;
            SecretKeySpec keySpec = new SecretKeySpec(pythonSig.getBytes(StandardCharsets.UTF_8), algorithm);


            mac = Mac.getInstance(algorithm);
            mac.init(keySpec);

            return mac.doFinal(data);

        } catch (NoSuchAlgorithmException | InvalidKeyException | IOException ex) {
            throw new RuntimeException("Erro interno ao gerar assinatura HMAC", ex);
        }
    }

    public String generatePass(String payload, String timestamp){

        String now = timestamp;
        String data = now + "." + payload;

        Mac mac;
        SecretKeySpec keySpec = new SecretKeySpec(pythonSig.getBytes(StandardCharsets.UTF_8), algorithm);

        try {
            mac = Mac.getInstance(algorithm);
            mac.init(keySpec);
        } catch (NoSuchAlgorithmException | InvalidKeyException ex){
            throw new InvalidCredentialsException("Invalid Pass");
        }
        byte[] hmacBytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));

        return HexFormat.of().formatHex(hmacBytes);

    }

    public String getHeaderSign(){
        return HEADER_SIGN;
    }

    public String getHeaderTime(){
        return HEADER_TIME;
    }

    @Transactional
    public MarketplaceSyncResponse getAccessToken(UUID marketplaceId, UUID tenantId){


        MarketplaceTokens store = marketplacesTokensRepo.findByPublicIdAndTenant_PublicId(marketplaceId,tenantId).orElseThrow(
                () -> new InvalidCredentialsException("Store not found.")
        );

        store = shopeeService.resolveValidTokenShopee(store);

        return new MarketplaceSyncResponse(Marketplace.SHOPEE
                ,store.getPublicId()
                ,store.getShopId()
                ,store.getAccessToken()
                ,store.getAccessTokenExpiresAt().toString()
                ,store.getTenant().getPublicId());

    }

    @Transactional
    public void publishSync(MarketplaceSyncRequest dto, UUID marketplaceTokensId){
        Long tenantId = TenantContext.required();

        MarketplaceTokens token = marketplacesTokensRepo.findByPublicIdAndTenant_Id(marketplaceTokensId,tenantId).orElseThrow(
                () -> new EntityNotFoundException("Invalid request: marketplace entity not found.")
        );

        if (dto.marketplace() != token.getMarketplace()){
            throw new InvalidCredentialsException("Invalid request: Invalid Marketplace");
        }

        MarketplaceSyncQueue queueBody = new MarketplaceSyncQueue(
                token.getPublicId()
                ,token.getTenant().getPublicId()
                ,token.getMarketplace()
                ,UUID.randomUUID());

        ObjectMapper mapper = new ObjectMapper();

        byte[] bodyBytes;

        try {
            bodyBytes = mapper.writeValueAsBytes(queueBody);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Internal error, please try again later" + e);
        }


        String timestamp = this.generateTimestampString();
        String sign = HexFormat.of().formatHex(generatePassForVerify(bodyBytes, timestamp));

        Message message = MessageBuilder.withBody(bodyBytes)
                .setHeader(getHeaderSign(),sign)
                .setHeader(getHeaderTime(),timestamp)
                .setContentType("application/json")
                .build();

        publisherService.publishSyncQueue(message, queueBody.marketplace());
    }

    private String generateTimestampString (){
        return LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS).format(TS_FMT);
    }



}

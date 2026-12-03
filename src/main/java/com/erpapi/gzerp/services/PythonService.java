package com.erpapi.gzerp.services;

import com.erpapi.gzerp.exceptions.InvalidCredentialsException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cglib.core.Local;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

@Service
public class PythonService {

    private final String algorithm = "HmacSha256";

    private final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSS");

    @Value("${PYTHON_SIGNATURE}")
    public String pythonSig;

    public void verifyAutenticity(String payload,String timestamp, String key ){

        if (!StringUtils.hasText(payload) || !StringUtils.hasText(timestamp) || !StringUtils.hasText(key)){
            throw new InvalidCredentialsException("Invalid Python Signature: Missing Arguments");
        }

        LocalDateTime expirationTimeAfter = LocalDateTime.now().plusMinutes(5L);

        LocalDateTime expirationTimeBefore = LocalDateTime.now().minusMinutes(5L);

        LocalDateTime time;

        try {
            time = LocalDateTime.parse(timestamp);
        }catch (DateTimeParseException ex){
            throw new InvalidCredentialsException("Invalid Python Signature: Invalid timestamp");
        }


        if (expirationTimeAfter.isBefore(time) || expirationTimeBefore.isAfter(time)){
            throw new InvalidCredentialsException("Invalid Python Signature: Expired Key");
        }

        byte[] trueKey = generatePass(payload).getBytes(StandardCharsets.UTF_8);

        if (!MessageDigest.isEqual(trueKey,key.getBytes(StandardCharsets.UTF_8)) ){
            throw new InvalidCredentialsException("Invalid Python Signature: Invalid Key");
        }

    }

    public String generatePass(String payload){

        String now = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS).format(TS_FMT);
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

        return Base64.getEncoder().encodeToString(hmacBytes);

    }


}

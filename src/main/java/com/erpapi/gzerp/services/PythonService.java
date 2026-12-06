package com.erpapi.gzerp.services;

import com.erpapi.gzerp.exceptions.InvalidCredentialsException;
import org.bouncycastle.util.encoders.Hex;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cglib.core.Local;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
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
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@Service
public class PythonService {

    private static final String HEADER_SIGN = "X-Sign";
    private static final String HEADER_TIME = "X-Timestamp";

    private final String algorithm = "HmacSha256";

    private final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSS");

    @Value("${PYTHON_SIGNATURE}")
    public String pythonSig;

    public void verifyAutenticity(byte[] payload,String timestamp, String signature ){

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

        return HexFormat.of().formatHex(hmacBytes);

    }


}

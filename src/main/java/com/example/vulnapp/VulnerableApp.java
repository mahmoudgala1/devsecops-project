package com.example.vulnapp;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Base64;
import java.util.Random;
import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;

/**
 * INTENTIONALLY VULNERABLE demo application.
 * Use ONLY to test SAST / DevSecOps pipelines (SonarQube, etc.).
 * NEVER deploy this code or copy these patterns into real projects.
 */
public class VulnerableApp {

    // VULN 1: Hardcoded credentials and secrets
    private static final String DB_USER = "sa";
    private static final String DB_PASSWORD = "SuperSecret123!";
    private static final String API_KEY = "AKIAIOSFODNN7EXAMPLE";
    private static final String AES_KEY = "1234567890123456";

    private final Connection connection;
    private final String baseDir;

    public VulnerableApp(String baseDir) throws SQLException {
        this.baseDir = baseDir;
        this.connection = DriverManager.getConnection(
                "jdbc:h2:mem:vulndb;DB_CLOSE_DELAY=-1", DB_USER, DB_PASSWORD);
        initDatabase();
    }

    private void initDatabase() throws SQLException {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("DROP TABLE IF EXISTS users");
            stmt.execute("CREATE TABLE users (id INT PRIMARY KEY, username VARCHAR(50), "
                    + "password VARCHAR(50), role VARCHAR(20))");
            stmt.execute("INSERT INTO users VALUES (1, 'admin', 'admin123', 'ADMIN')");
            stmt.execute("INSERT INTO users VALUES (2, 'alice', 'alice123', 'USER')");
            stmt.execute("INSERT INTO users VALUES (3, 'bob', 'bob123', 'USER')");
        }
    }

    // VULN 2: SQL injection (string concatenation) + VULN 3: resource leak (stmt/rs never closed)
    public String findUser(String username) throws SQLException {
        String query = "SELECT username FROM users WHERE username = '" + username + "'";
        Statement stmt = connection.createStatement();
        ResultSet rs = stmt.executeQuery(query);
        StringBuilder result = new StringBuilder();
        while (rs.next()) {
            if (result.length() > 0) {
                result.append(",");
            }
            result.append(rs.getString("username"));
        }
        return result.toString();
    }

    // VULN 2b: SQL injection allowing authentication bypass
    public boolean login(String username, String password) throws SQLException {
        String query = "SELECT * FROM users WHERE username = '" + username
                + "' AND password = '" + password + "'";
        Statement stmt = connection.createStatement();
        ResultSet rs = stmt.executeQuery(query);
        boolean success = rs.next();
        logLogin(username, password);
        return success;
    }

    // VULN 4: OS command injection
    public String runCommand(String host) throws IOException {
        Process process = Runtime.getRuntime().exec(
                new String[] {"sh", "-c", "echo Looking up " + host});
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder output = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            output.append(line).append("\n");
        }
        return output.toString();
    }

    // VULN 5: Path traversal (no normalization / validation) + VULN 3b: reader never closed
    public String readFile(String fileName) throws IOException {
        File file = new File(baseDir, fileName);
        BufferedReader reader = new BufferedReader(new FileReader(file));
        StringBuilder content = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            content.append(line).append("\n");
        }
        return content.toString();
    }

    // VULN 6: Weak hashing algorithm (MD5, unsalted)
    public String md5Hash(String input) throws GeneralSecurityException {
        MessageDigest md = MessageDigest.getInstance("MD5");
        byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte b : digest) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }

    // VULN 7: Weak cipher mode (AES/ECB) with hardcoded key
    public String encrypt(String data) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(AES_KEY.getBytes(StandardCharsets.UTF_8), "AES"));
        return Base64.getEncoder().encodeToString(cipher.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }

    public String decrypt(String encrypted) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(AES_KEY.getBytes(StandardCharsets.UTF_8), "AES"));
        return new String(cipher.doFinal(Base64.getDecoder().decode(encrypted)), StandardCharsets.UTF_8);
    }

    // VULN 8: Insecure randomness for a security token
    public String generateToken() {
        Random random = new Random();
        return Long.toHexString(random.nextLong());
    }

    // VULN 9: Insecure deserialization of untrusted data
    public Object deserialize(byte[] data) throws IOException, ClassNotFoundException {
        ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(data));
        return ois.readObject();
    }

    // VULN 10: XXE - XML parser with external entities enabled by default
    public String parseXml(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        Document doc = factory.newDocumentBuilder()
                .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        return doc.getDocumentElement().getNodeName();
    }

    // VULN 11: Sensitive data written to logs
    private void logLogin(String username, String password) {
        System.out.println("Login attempt user=" + username + " password=" + password
                + " apiKey=" + API_KEY);
    }

    // VULN 12: Empty catch block swallows errors
    public int safeParseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            // ignored
        }
        return 0;
    }

    // VULN 13: Possible null pointer dereference
    public String getRoleLabel(String username) {
        String role = null;
        if ("admin".equals(username)) {
            role = "ADMIN";
        }
        return role.toLowerCase();
    }

    public static void main(String[] args) throws Exception {
        VulnerableApp app = new VulnerableApp(System.getProperty("java.io.tmpdir"));
        System.out.println("Users: " + app.findUser("alice"));
        System.out.println("Token: " + app.generateToken());
        System.out.println("MD5:   " + app.md5Hash("password"));
    }
}

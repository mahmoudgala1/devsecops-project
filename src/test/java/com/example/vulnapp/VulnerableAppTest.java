package com.example.vulnapp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.ObjectOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

class VulnerableAppTest {

    @TempDir
    Path tempDir;

    private VulnerableApp app;

    @BeforeEach
    void setUp() throws Exception {
        Path dataDir = Files.createDirectories(tempDir.resolve("data"));
        Files.writeString(dataDir.resolve("hello.txt"), "hello world");
        Files.writeString(tempDir.resolve("secret.txt"), "top secret");
        app = new VulnerableApp(dataDir.toString());
    }

    @Test
    void findUser_returnsExistingUser() throws Exception {
        assertEquals("alice", app.findUser("alice"));
    }

    @Test
    void findUser_unknownUser_returnsEmpty() throws Exception {
        assertEquals("", app.findUser("nobody"));
    }

    @Test
    void findUser_sqlInjection_returnsAllUsers() throws Exception {
        String result = app.findUser("x' OR '1'='1");
        assertTrue(result.contains("admin"));
        assertTrue(result.contains("alice"));
        assertTrue(result.contains("bob"));
    }

    @Test
    void login_validCredentials_succeeds() throws Exception {
        assertTrue(app.login("admin", "admin123"));
    }

    @Test
    void login_wrongPassword_fails() throws Exception {
        assertFalse(app.login("admin", "wrong"));
    }

    @Test
    void login_sqlInjection_bypassesAuthentication() throws Exception {
        assertTrue(app.login("admin", "' OR '1'='1"));
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void runCommand_echoesHost() throws Exception {
        assertTrue(app.runCommand("example.com").contains("example.com"));
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    void runCommand_commandInjection_executesExtraCommand() throws Exception {
        assertTrue(app.runCommand("x; echo INJECTED").contains("INJECTED"));
    }

    @Test
    void readFile_readsFileInsideBaseDir() throws Exception {
        assertEquals("hello world\n", app.readFile("hello.txt"));
    }

    @Test
    void readFile_pathTraversal_readsFileOutsideBaseDir() throws Exception {
        assertEquals("top secret\n", app.readFile("../secret.txt"));
    }

    @Test
    void md5Hash_returnsKnownDigest() throws Exception {
        assertEquals("5f4dcc3b5aa765d61d8327deb882cf99", app.md5Hash("password"));
    }

    @Test
    void encryptDecrypt_roundTrip() throws Exception {
        String encrypted = app.encrypt("sensitive data");
        assertNotEquals("sensitive data", encrypted);
        assertEquals("sensitive data", app.decrypt(encrypted));
    }

    @Test
    void generateToken_returnsNonEmptyToken() {
        assertFalse(app.generateToken().isEmpty());
    }

    @Test
    void deserialize_roundTrip() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject("hello");
        }
        assertEquals("hello", app.deserialize(bytes.toByteArray()));
    }

    @Test
    void parseXml_returnsRootElementName() throws Exception {
        assertEquals("root", app.parseXml("<root><child/></root>"));
    }

    @Test
    void safeParseInt_validAndInvalid() {
        assertEquals(42, app.safeParseInt("42"));
        assertEquals(0, app.safeParseInt("abc"));
    }

    @Test
    void getRoleLabel_admin_returnsLowercase() {
        assertEquals("admin", app.getRoleLabel("admin"));
    }

    @Test
    void getRoleLabel_nonAdmin_throwsNullPointerException() {
        assertThrows(NullPointerException.class, () -> app.getRoleLabel("alice"));
    }

    @Test
    void passwordBytesAreUtf8() {
        assertEquals(5, "admin".getBytes(StandardCharsets.UTF_8).length);
    }
}

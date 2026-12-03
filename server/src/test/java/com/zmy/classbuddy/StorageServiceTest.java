package com.zmy.classbuddy;

import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.service.StorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storesWithUuidAndReadsResource() throws Exception {
        StorageService service = new StorageService(tempDir.toString());
        service.init();
        StorageService.StoredFile stored = service.store(new MockMultipartFile("file", "../../secret.png",
                "image/png", new byte[]{1, 2, 3}));
        assertTrue(stored.fileName().matches("[0-9a-f-]{36}\\.png"));
        assertEquals("/api/files/" + stored.fileName(), stored.url());
        assertEquals(3, stored.size());
        assertTrue(Files.exists(tempDir.resolve(stored.fileName())));
        assertEquals(3, service.load(stored.fileName()).contentLength());
    }

    @Test
    void rejectsIllegalTypeAndEmptyFile() {
        StorageService service = new StorageService(tempDir.toString());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class,
                () -> service.store(new MockMultipartFile("file", "a.exe", "application/octet-stream", new byte[]{1}))).getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class,
                () -> service.store(new MockMultipartFile("file", "a.png", "image/png", new byte[0]))).getStatus());
    }

    @Test
    void rejectsPathTraversalAndUnknownFile() {
        StorageService service = new StorageService(tempDir.toString());
        service.init();
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class,
                () -> service.load("../application.yml")).getStatus());
        assertEquals(HttpStatus.BAD_REQUEST, assertThrows(ApiException.class,
                () -> service.load("a/b.png")).getStatus());
        assertEquals(HttpStatus.NOT_FOUND, assertThrows(ApiException.class,
                () -> service.load("missing.png")).getStatus());
    }

    @Test
    void createsStorageDirectoryOnStartup() {
        Path nested = tempDir.resolve("a/b/uploads");
        new StorageService(nested.toString()).init();
        assertTrue(Files.isDirectory(nested));
    }
}

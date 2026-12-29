package org.afonso.teamsync.service;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

class SupabaseStorageServiceTest {

    @Test
    void rejectsUploadWhenStorageIsNotConfigured() {
        var service = new SupabaseStorageService();
        var file = new MockMultipartFile("file", "p.png", "image/png", new byte[]{1});
        assertThatThrownBy(() -> service.uploadManagerProfilePicture(UUID.randomUUID(), file))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Supabase storage is not configured");
    }

    @Test
    void rejectsMissingEmptyOversizedAndUnsupportedFiles() {
        var service = new SupabaseStorageService();
        configure(service);
        var id = UUID.randomUUID();
        assertThatThrownBy(() -> service.uploadManagerProfilePicture(id, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Profile picture file is required");
        var empty = new MockMultipartFile("file", "p.png", "image/png", new byte[0]);
        assertThatThrownBy(() -> service.uploadManagerProfilePicture(id, empty))
                .isInstanceOf(IllegalArgumentException.class);
        var big = new MockMultipartFile("file", "p.png", "image/png", new byte[5 * 1024 * 1024 + 1]);
        assertThatThrownBy(() -> service.uploadManagerProfilePicture(id, big))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("5 MB");
        var unsupported = new MockMultipartFile("file", "x.gif", "image/gif", new byte[]{1});
        assertThatThrownBy(() -> service.uploadManagerProfilePicture(id, unsupported))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("JPEG, PNG, or WebP");
    }

    @Test
    void deleteRequiresConfiguration() {
        var service = new SupabaseStorageService();
        assertThatThrownBy(() -> service.deleteManagerProfilePicture(UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Supabase storage is not configured");
    }

    private void configure(SupabaseStorageService s) {
        ReflectionTestUtils.setField(s, "supabaseUrl", "https://example.supabase.co");
        ReflectionTestUtils.setField(s, "serviceRoleKey", "secret");
        ReflectionTestUtils.setField(s, "bucket", "avatars");
    }
}

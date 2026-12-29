package org.afonso.teamsync.service;

import org.afonso.exceptions.ResourceNotFoundException;
import org.afonso.teamsync.dto.AddressRequest;
import org.afonso.teamsync.entity.Address;
import org.afonso.teamsync.repository.AddressRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AddressServiceTest {
    @Mock
    private AddressRepository repo;
    @InjectMocks
    private AddressService service;

    @Test
    void getAllReturnsRepositoryResults() {
        var rows = List.of(new Address());
        when(repo.findAll()).thenReturn(rows);
        assertThat(service.getAll()).isSameAs(rows);
    }

    @Test
    void getByIdReturnsAddressOrThrows() {
        var id = UUID.randomUUID();
        var a = new Address();
        when(repo.findById(id)).thenReturn(Optional.of(a));
        assertThat(service.getById(id)).isSameAs(a);
        when(repo.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getById(id)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createCopiesRequestAndSaves() {
        var r = new AddressRequest();
        r.setStreet("Main");
        r.setCity("Porto");
        r.setDistrict("North");
        r.setPostalCode("4000");
        r.setCountry("Portugal");
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
        var a = service.create(r);
        assertThat(a.getStreet()).isEqualTo("Main");
        assertThat(a.getCity()).isEqualTo("Porto");
        assertThat(a.getDistrict()).isEqualTo("North");
        assertThat(a.getPostalCode()).isEqualTo("4000");
        assertThat(a.getCountry()).isEqualTo("Portugal");
    }

    @Test
    void updateChangesProvidedFieldsAndDeleteRemovesFoundAddress() {
        var id = UUID.randomUUID();
        var a = new Address();
        a.setCity("Porto");
        when(repo.findById(id)).thenReturn(Optional.of(a));
        when(repo.save(a)).thenReturn(a);
        var r = new AddressRequest();
        r.setStreet("New St");
        assertThat(service.update(id, r)).isSameAs(a);
        assertThat(a.getStreet()).isEqualTo("New St");
        assertThat(a.getCity()).isEqualTo("Porto");
        service.delete(id);
        verify(repo).delete(a);
    }

    @Test
    void updateAndDeleteThrowWhenMissing() {
        var id = UUID.randomUUID();
        when(repo.findById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.update(id, new AddressRequest()))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.delete(id)).isInstanceOf(ResourceNotFoundException.class);
        verify(repo, never()).delete(any());
    }
}

package org.afonso.teamsync.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.afonso.teamsync.dto.GroupRequest;
import org.afonso.teamsync.dto.GroupResponse;
import org.afonso.teamsync.security.AuthUtils;
import org.afonso.teamsync.service.GroupService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
public class GroupController {
    private final GroupService service;
    private final AuthUtils authUtils;

    @GetMapping
    public List<GroupResponse> getAll() {
        return service.getAll(authUtils.getAuthenticatedTeamId());
    }

    @GetMapping("/{id}")
    public GroupResponse getById(@PathVariable UUID id) {
        return service.getById(id, authUtils.getAuthenticatedTeamId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GroupResponse create(@Valid @RequestBody GroupRequest request) {
        return service.create(request, authUtils.getAuthenticatedTeamId());
    }

    @PutMapping("/{id}")
    public GroupResponse update(@PathVariable UUID id, @Valid @RequestBody GroupRequest request) {
        return service.update(id, request, authUtils.getAuthenticatedTeamId());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id, authUtils.getAuthenticatedTeamId());
    }
}

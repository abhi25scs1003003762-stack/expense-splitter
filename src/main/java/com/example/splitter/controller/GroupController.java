package com.example.splitter.controller;

import com.example.splitter.dto.AddMemberRequest;
import com.example.splitter.dto.CreateGroupRequest;
import com.example.splitter.dto.GroupResponse;
import com.example.splitter.service.GroupService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
public class GroupController {

    private final GroupService groupService;

    @PostMapping
    public ResponseEntity<GroupResponse> create(Authentication auth,
                                                @Valid @RequestBody CreateGroupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(groupService.createGroup(auth.getName(), request));
    }

    @GetMapping
    public ResponseEntity<List<GroupResponse>> myGroups(Authentication auth) {
        return ResponseEntity.ok(groupService.getMyGroups(auth.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<GroupResponse> getGroup(Authentication auth, @PathVariable Long id) {
        return ResponseEntity.ok(groupService.getGroup(auth.getName(), id));
    }

    @PostMapping("/{id}/members")
    public ResponseEntity<GroupResponse> addMember(Authentication auth,
                                                   @PathVariable Long id,
                                                   @Valid @RequestBody AddMemberRequest request) {
        return ResponseEntity.ok(groupService.addMember(auth.getName(), id, request));
    }
}
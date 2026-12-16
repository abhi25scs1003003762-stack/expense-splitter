package com.example.splitter.dto;

import java.util.List;

public record GroupResponse(Long id, String name, UserResponse createdBy, List<UserResponse> members) {}
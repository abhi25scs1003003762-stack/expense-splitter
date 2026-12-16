package com.example.splitter.service;

import com.example.splitter.dto.AddMemberRequest;
import com.example.splitter.dto.CreateGroupRequest;
import com.example.splitter.dto.GroupResponse;
import com.example.splitter.dto.UserResponse;
import com.example.splitter.entity.ExpenseGroup;
import com.example.splitter.entity.User;
import com.example.splitter.exception.ForbiddenException;
import com.example.splitter.exception.ResourceNotFoundException;
import com.example.splitter.repository.GroupRepository;
import com.example.splitter.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GroupService {

    private final GroupRepository groupRepository;
    private final UserRepository userRepository;

    @Transactional
    public GroupResponse createGroup(String ownerEmail, CreateGroupRequest request) {
        User owner = getUser(ownerEmail);
        ExpenseGroup group = ExpenseGroup.builder()
                .name(request.name())
                .createdBy(owner)
                .build();
        group.getMembers().add(owner);
        return toResponse(groupRepository.save(group));
    }

    @Transactional(readOnly = true)
    public List<GroupResponse> getMyGroups(String email) {
        User user = getUser(email);
        return groupRepository.findByMembers_Id(user.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public GroupResponse getGroup(String email, Long groupId) {
        return toResponse(findGroupForMember(email, groupId));
    }

    @Transactional
    public GroupResponse addMember(String requesterEmail, Long groupId, AddMemberRequest request) {
        ExpenseGroup group = findGroupForMember(requesterEmail, groupId);

        User newMember = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new ResourceNotFoundException("No user found with that email"));

        boolean alreadyMember = group.getMembers().stream()
                .anyMatch(m -> m.getId().equals(newMember.getId()));
        if (alreadyMember) {
            throw new IllegalArgumentException("User is already a member of this group");
        }

        group.getMembers().add(newMember);
        return toResponse(groupRepository.save(group));
    }

    public ExpenseGroup findGroupForMember(String email, Long groupId) {
        User user = getUser(email);
        ExpenseGroup group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group not found"));

        boolean isMember = group.getMembers().stream()
                .anyMatch(m -> m.getId().equals(user.getId()));
        if (!isMember) {
            throw new ForbiddenException("You are not a member of this group");
        }
        return group;
    }

    private User getUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private GroupResponse toResponse(ExpenseGroup group) {
        List<UserResponse> members = group.getMembers().stream()
                .map(u -> new UserResponse(u.getId(), u.getName(), u.getEmail()))
                .toList();
        User creator = group.getCreatedBy();
        return new GroupResponse(
                group.getId(),
                group.getName(),
                new UserResponse(creator.getId(), creator.getName(), creator.getEmail()),
                members);
    }
}
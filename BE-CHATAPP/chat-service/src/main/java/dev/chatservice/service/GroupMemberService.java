package dev.chatservice.service;

import dev.chatservice.entity.GroupMember;

import java.util.List;
import java.util.UUID;

public interface GroupMemberService {
    List<GroupMember> getList();
    List<GroupMember> getByGroupId(UUID groupId);
    GroupMember getById(UUID id);
    GroupMember save(GroupMember groupMember);
    int deleteById(UUID id);
    GroupMember getByUserId(UUID userId);
    GroupMember getByGroupIdAndUserId(UUID groupId, UUID userId);
    List<GroupMember> getAllByUserId(UUID userId);
}

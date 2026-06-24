package dev.chatservice.repository;

import dev.chatservice.entity.GroupMember;
import java.util.List;
import java.util.UUID;

public interface GroupMemberRepository{
    List<GroupMember> getList();
    List<GroupMember> getByGroupId(UUID groupId);
    List<GroupMember> getAllByUserId(UUID userId);
    GroupMember getById(UUID id);
    GroupMember save(GroupMember groupMember);
    int deleteById(UUID id);
    GroupMember getByUserId(UUID userId);
    GroupMember getByGroupIdAndUserId(UUID groupId, UUID userId);
}

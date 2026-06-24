package dev.chatservice.service.serviceImpl;

import dev.chatservice.entity.GroupMember;
import dev.chatservice.repository.GroupMemberRepository;
import dev.chatservice.service.GroupMemberService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class GroupMemberServiceImpl implements GroupMemberService {
    @Autowired
    private GroupMemberRepository groupMemberRepository;
    @Override
    public List<GroupMember> getList() {
        return groupMemberRepository.getList();
    }

    @Override
    public List<GroupMember> getByGroupId(UUID groupId) {
        return groupMemberRepository.getByGroupId(groupId);
    }

    @Override
    public GroupMember getById(UUID id) {
        return groupMemberRepository.getById(id);
    }

    @Override
    public GroupMember save(GroupMember groupMember) {
        return groupMemberRepository.save(groupMember);
    }

    @Override
    public int deleteById(UUID id) {
        return groupMemberRepository.deleteById(id);
    }

    @Override
    public GroupMember getByUserId(UUID userId) {
        return groupMemberRepository.getByUserId(userId);
    }

    @Override
    public GroupMember getByGroupIdAndUserId(UUID groupId, UUID userId) {
        return groupMemberRepository.getByGroupIdAndUserId(groupId, userId);
    }

    @Override
    public List<GroupMember> getAllByUserId(UUID userId) {
        return groupMemberRepository.getAllByUserId(userId);
    }
}

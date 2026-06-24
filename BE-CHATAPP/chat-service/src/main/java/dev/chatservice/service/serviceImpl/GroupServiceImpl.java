package dev.chatservice.service.serviceImpl;

import dev.chatservice.entity.Group;
import dev.chatservice.repository.GroupRepository;
import dev.chatservice.service.GroupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class GroupServiceImpl implements GroupService {

    @Autowired
    private GroupRepository groupRepository;

    @Override
    public List<Group> getList() {
        return groupRepository.getList();
    }

    @Override
    public Group getById(UUID id) {
        return groupRepository.getById(id);
    }

    @Override
    public Group save(Group group) {
        return  groupRepository.save(group);
    }

    @Override
    public int deleteById(UUID id) {
        return groupRepository.deleteById(id);
    }

    @Override
    public Group getByConversationId(UUID conversationId) {
        return groupRepository.getByConversationId(conversationId);
    }
}

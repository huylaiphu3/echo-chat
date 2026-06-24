package dev.chatservice.service;

import dev.chatservice.entity.Group;

import java.util.List;
import java.util.UUID;

public interface GroupService {
    List<Group> getList();
    Group getById(UUID id);
    Group save(Group group);
    int deleteById(UUID id);
    Group getByConversationId(UUID conversationId);
}

package dev.chatservice.repository;

import dev.chatservice.entity.Group;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

public interface GroupRepository {
    List<Group> getList();
    Group getById(UUID id);
    Group save(Group group);
    int deleteById(UUID id);
    Group getByConversationId(UUID conversationId);

}

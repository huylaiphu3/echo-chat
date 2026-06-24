package dev.chatapp.message_service.repository;

import dev.chatapp.message_service.entity.Message_Receipt;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.UUID;

public interface MessageReceiptRepository extends MongoRepository<Message_Receipt, UUID> {
}

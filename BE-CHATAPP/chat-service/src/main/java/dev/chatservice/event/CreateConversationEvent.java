package dev.chatservice.event;

import dev.chatservice.dto.MemberDTO;
import dev.chatservice.dto.UserOneToOneDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateConversationEvent {
    private List<MemberDTO> members;
    private UserOneToOneDTO userOneToOneDTO;
    private String conversationType;
}

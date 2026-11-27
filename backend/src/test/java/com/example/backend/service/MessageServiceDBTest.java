package com.example.backend.service;
import com.example.backend.dto.*;
import com.example.backend.entity.*;
import com.example.backend.exception.*;
import com.example.backend.mapper.*;
import com.example.backend.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import java.util.List;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({MessageService.class, RoleService.class, MessageMapperImpl.class,
        ContactMapperImpl.class, TestData.class})
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:messagetest;MODE=MySQL;NON_KEYWORDS=USER",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect"
})
class MessageServiceDbTest {

    @Autowired MessageService messageService;
    @Autowired TestData data;
    @Autowired UserRepository userRepository;

    @Test
    void send_clientToSupervisor_succeeds() {
        Integer client = data.newClient("anna");
        Integer supervisor = data.newSupervisor("boss");

        MessageResponse response = messageService.send(client, request(supervisor, "Hello"));

        assertEquals(client, response.getSenderId());
        assertEquals(supervisor, response.getReceiverId());
    }

    @Test
    void send_clientToClient_throwsForbidden() {
        Integer anna = data.newClient("anna");
        Integer marko = data.newClient("marko");

        assertThrows(ForbiddenException.class, () -> messageService.send(anna, request(marko, "Hi")));
    }

    @Test
    void send_toSelf_throwsForbidden() {
        Integer supervisor = data.newSupervisor("boss");

        assertThrows(ForbiddenException.class, () -> messageService.send(supervisor, request(supervisor, "Hi")));
    }

    @Test
    void send_fromInactiveUser_throwsForbidden() {
        Integer client = data.newClient("anna");
        Integer supervisor = data.newSupervisor("boss");
        userRepository.findById(client).orElseThrow().setStatus(User.UserStatus.inactive);

        assertThrows(ForbiddenException.class, () -> messageService.send(client, request(supervisor, "Hi")));
    }

    @Test
    void markAsRead_byNonReceiver_throwsNotFound() {
        Integer client = data.newClient("anna");
        Integer supervisor = data.newSupervisor("boss");
        Integer messageId = messageService.send(client, request(supervisor, "Hello")).getIdMessage();

        assertThrows(ResourceNotFoundException.class, () -> messageService.markAsRead(client, messageId));
    }

    @Test
    void markAsRead_byReceiver_marksMessageRead() {
        Integer client = data.newClient("anna");
        Integer supervisor = data.newSupervisor("boss");
        Integer messageId = messageService.send(client, request(supervisor, "Hello")).getIdMessage();

        MessageResponse response = messageService.markAsRead(supervisor, messageId);

        assertTrue(response.getIsRead());
        assertTrue(messageService.getUnread(supervisor).isEmpty());
    }

    @Test
    void getUnread_returnsOnlyOwnMessages() {
        Integer anna = data.newClient("anna");
        Integer marko = data.newClient("marko");
        Integer supervisor = data.newSupervisor("boss");
        messageService.send(anna, request(supervisor, "From Anna"));

        assertEquals(1, messageService.getUnread(supervisor).size());
        assertTrue(messageService.getUnread(marko).isEmpty());
    }

    @Test
    void getConversation_includesBothDirections() {
        Integer client = data.newClient("anna");
        Integer supervisor = data.newSupervisor("boss");
        messageService.send(client, request(supervisor, "Question"));
        messageService.send(supervisor, request(client, "Answer"));

        PageResponse<MessageResponse> page =
                messageService.getConversation(client, supervisor, PageRequest.of(0, 10, Sort.by("idMessage")));

        assertEquals(2, page.totalElements());
    }

    @Test
    void getConversation_betweenTwoClients_throwsForbidden() {
        Integer anna = data.newClient("anna");
        Integer marko = data.newClient("marko");

        assertThrows(ForbiddenException.class,
                () -> messageService.getConversation(anna, marko, PageRequest.of(0, 10)));
    }

    @Test
    void getContacts_listsPartnerWithRole() {
        Integer client = data.newClient("anna");
        Integer supervisor = data.newSupervisor("boss");
        messageService.send(client, request(supervisor, "Hello"));

        List<ContactResponse> contacts = messageService.getContacts(client);

        assertEquals(1, contacts.size());
        assertEquals("SUPERVISOR", contacts.get(0).getRole());
    }

    private SendMessageRequest request(Integer receiverId, String content) {
        SendMessageRequest r = new SendMessageRequest();
        r.setReceiverId(receiverId);
        r.setContent(content);
        return r;
    }
}

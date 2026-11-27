package com.example.backend.repository;

import com.example.backend.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Integer> {

    @EntityGraph(attributePaths = {"sender", "receiver"})
    @Query("""
            select m from Message m
            where (m.sender.idUser = :userA and m.receiver.idUser = :userB)
               or (m.sender.idUser = :userB and m.receiver.idUser = :userA)
            """)
    Page<Message> findConversation(@Param("userA") Integer userA,
                                   @Param("userB") Integer userB,
                                   Pageable pageable);

    @EntityGraph(attributePaths = {"sender", "receiver"})
    List<Message> findByReceiver_IdUserAndIsReadFalse(Integer receiverId);

    @EntityGraph(attributePaths = {"sender", "receiver"})
    List<Message> findBySender_IdUserOrReceiver_IdUser(Integer senderId, Integer receiverId);
}
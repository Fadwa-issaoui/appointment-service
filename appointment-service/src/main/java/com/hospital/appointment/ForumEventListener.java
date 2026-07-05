package com.hospital.appointment;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ForumEventListener {

    @KafkaListener(topics = "forum.post.created", groupId = "appointment-group")
    public void onPostCreated(String message) {
        System.out.println("New post event: " + message);
    }
}
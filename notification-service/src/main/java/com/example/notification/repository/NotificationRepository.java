package com.example.notification.repository;

import com.example.notification.model.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import java.time.Instant;
import java.util.List;

public interface NotificationRepository extends MongoRepository<Notification, String> {
    
    List<Notification> findByPaymentId(String paymentId);
    
    Page<Notification> findByAccountId(String accountId, Pageable pageable);
    
    @Query("{ 'accountId': ?0, 'createdAt': { $gte: ?1, $lt: ?2 } }")
    List<Notification> findByAccountIdAndCreatedAtBetween(String accountId, Instant start, Instant end);
    
    Page<Notification> findByAccountIdAndStatus(String accountId, Notification.NotificationStatus status, Pageable pageable);
    
    Page<Notification> findByAccountIdAndChannel(String accountId, Notification.NotificationChannel channel, Pageable pageable);
    
    @Query("{ 'accountId': ?0, 'status': ?1, 'channel': ?2, 'createdAt': { $gte: ?3, $lt: ?4 } }")
    Page<Notification> findByAccountIdAndStatusAndChannelAndCreatedAtBetween(
            String accountId, 
            Notification.NotificationStatus status, 
            Notification.NotificationChannel channel, 
            Instant start, 
            Instant end, 
            Pageable pageable);
    
    List<Notification> findByStatusAndRetryCountLessThan(Notification.NotificationStatus status, Integer maxRetries);
}

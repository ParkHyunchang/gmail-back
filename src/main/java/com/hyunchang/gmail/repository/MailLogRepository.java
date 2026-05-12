package com.hyunchang.gmail.repository;

import com.hyunchang.gmail.entity.MailLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MailLogRepository extends JpaRepository<MailLog, Long> {
    Page<MailLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
}

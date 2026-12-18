package com.dhafer.claims.claim;

import com.dhafer.claims.user.User;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClaimRepository extends JpaRepository<Claim, Long> {

    Page<Claim> findByMember(User member, Pageable pageable);

    Page<Claim> findByMemberAndStatus(User member, ClaimStatus status, Pageable pageable);

    Page<Claim> findByStatus(ClaimStatus status, Pageable pageable);

    /** Total already reimbursed (approved or paid) to a member for services in a date range. */
    @Query("""
            select coalesce(sum(c.approvedAmount), 0) from Claim c
            where c.member = :member and c.status in :statuses
              and c.serviceDate between :from and :to
            """)
    BigDecimal sumApproved(@Param("member") User member,
                           @Param("statuses") Collection<ClaimStatus> statuses,
                           @Param("from") LocalDate from, @Param("to") LocalDate to);
}

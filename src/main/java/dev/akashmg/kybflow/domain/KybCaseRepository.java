package dev.akashmg.kybflow.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface KybCaseRepository extends JpaRepository<KybCase, Long> {
    List<KybCase> findAllByOrderByIdDesc();
    List<KybCase> findByStatusOrderByRiskScoreDescIdAsc(CaseStatus status);
}

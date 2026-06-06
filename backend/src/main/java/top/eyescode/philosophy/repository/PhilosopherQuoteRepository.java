package top.eyescode.philosophy.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import top.eyescode.philosophy.model.PhilosopherQuote;

import java.util.List;

public interface PhilosopherQuoteRepository extends JpaRepository<PhilosopherQuote, Long> {

    List<PhilosopherQuote> findByPhilosopherIdOrderBySortOrderAsc(Long philosopherId);
}

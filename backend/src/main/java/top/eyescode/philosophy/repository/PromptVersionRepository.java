package top.eyescode.philosophy.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import top.eyescode.philosophy.model.PromptVersion;

import java.util.Optional;

public interface PromptVersionRepository extends JpaRepository<PromptVersion, Long> {

    Optional<PromptVersion> findByPhilosopherIdAndVersion(Long philosopherId, String version);

    Optional<PromptVersion> findFirstByPhilosopherIdAndIsActiveTrueOrderByVersionDesc(Long philosopherId);
}

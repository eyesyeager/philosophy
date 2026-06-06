package top.eyescode.philosophy.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import top.eyescode.philosophy.model.SysConfig;

import java.util.List;
import java.util.Optional;

public interface SysConfigRepository extends JpaRepository<SysConfig, Long> {

    Optional<SysConfig> findByConfigGroupAndConfigKey(String configGroup, String configKey);

    List<SysConfig> findByIsFrontendTrue();
}

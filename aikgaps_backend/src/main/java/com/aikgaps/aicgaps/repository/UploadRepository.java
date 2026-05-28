package com.aikgaps.aicgaps.repository;

import com.aikgaps.aicgaps.model.Upload;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface UploadRepository extends JpaRepository<Upload, UUID> {
}

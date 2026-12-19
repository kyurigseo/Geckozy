package com.likelion.backend.domain.sensor.repository;

import com.likelion.backend.domain.sensor.entity.Sensor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SensorRepository extends JpaRepository<Sensor, Long> {
    Optional<Sensor> findByEnclosure_Id(Long enclosureId);

    Optional<Sensor> findByDeviceIdentifier(String deviceIdentifier);

    List<Sensor> findByStatus(Sensor.Status status);

    @Query("select s.enclosure.id from Sensor s")
    List<Long> findAllEnclosureIds();

}
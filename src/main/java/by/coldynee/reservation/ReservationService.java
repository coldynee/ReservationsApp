package by.coldynee.reservation;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ReservationService {

    private final ReservationRepository repository;

    private final Logger log = LoggerFactory.getLogger(ReservationService.class);


    public ReservationService(ReservationRepository repository) {
        this.repository = repository;
    }

    public Reservation getReservationById(
            Long id
    ) {
        repository.findAllByStatusIs(ReservationStatus.APPROVED);
        ReservationEntity reservationEntity = repository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Not found reservation by id = " + id)
        );

        return toDomainReservation(reservationEntity);
    }

    public List<Reservation> findAllReservation() {

        List<ReservationEntity> allEntities = repository.findAll();

        return allEntities.stream()
                .map(this::toDomainReservation)
                .toList();
    }

    public Reservation createReservation(Reservation reservationToCreate) {
        if (reservationToCreate.status() != null) {
            throw new IllegalArgumentException("Status should be empty");
        }
        if (!reservationToCreate.endDate().isAfter(reservationToCreate.startDate()))
            throw new IllegalStateException("End date should be after start date");
        var entityToSave = new ReservationEntity(
                null,
                reservationToCreate.userId(),
                reservationToCreate.roomId(),
                reservationToCreate.startDate(),
                reservationToCreate.endDate(),
                ReservationStatus.PENDING
        );
        var savedEntity = repository.save(entityToSave);
        return toDomainReservation(savedEntity);
    }

    public Reservation updateReservation(
            Long id,
            Reservation reservationToUpdate
    ) {
        var reservationEntity = repository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Not found reservation by id " + id)
        );

        if (reservationEntity.getStatus() != ReservationStatus.PENDING)
            throw new IllegalStateException("Cannot modify reservation: status " + reservationEntity.getStatus());

        if (!reservationToUpdate.endDate().isAfter(reservationToUpdate.startDate()))
            throw new IllegalStateException("End date should be after start date");

        var reservationToSave = new ReservationEntity(
                reservationEntity.getId(),
                reservationToUpdate.userId(),
                reservationToUpdate.roomId(),
                reservationToUpdate.startDate(),
                reservationToUpdate.endDate(),
                ReservationStatus.PENDING
        );
        var updatedReservation = repository.save(reservationToSave);
        return toDomainReservation(updatedReservation);
    }

    @Transactional
    public void cancelReservation(Long id) {
        var reservation = repository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Not found reservation")
        );
        if (reservation.getStatus().equals(ReservationStatus.APPROVED))
            throw new IllegalStateException("Cannot cancel approve reservation");
        if (reservation.getStatus().equals(ReservationStatus.CANCELLED))
            throw new IllegalStateException("Cannot cancel cancelled reservation");

        repository.setStatus(id, ReservationStatus.CANCELLED);
        log.info("Successfully cancelled reservation: id={}", id);
    }

    public Reservation approveReservation(Long id) {
        var reservationEntity = repository.findById(id).orElseThrow(
                () -> new EntityNotFoundException("Not found reservation by id " + id)
        );

        if (reservationEntity.getStatus() != ReservationStatus.PENDING)
            throw new IllegalStateException("Cannot approve reservation: status " + reservationEntity.getStatus());
        boolean isConflict = repository.existsConflictingReservation(
                reservationEntity.getRoomId(),
                reservationEntity.getStartDate(),
                reservationEntity.getEndDate()
        );
        if (isConflict)
            throw new IllegalStateException("Cannot approve reservation because of conflict");


        reservationEntity.setStatus(ReservationStatus.APPROVED);
        repository.save(reservationEntity);

        return toDomainReservation(reservationEntity);
    }

    private Reservation toDomainReservation(
            ReservationEntity reservation
    ) {
        return new Reservation(
                reservation.getId(),
                reservation.getUserId(),
                reservation.getRoomId(),
                reservation.getStartDate(),
                reservation.getEndDate(),
                reservation.getStatus()
        );
    }
}

package ru.skillbox.socialnetwork.account.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.skillbox.socialnetwork.account.entity.AccountEntity;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import java.util.List;


@Repository
public interface AccountRepository extends JpaRepository<AccountEntity, UUID> {

    Optional<AccountEntity> findByEmail(String email);
    List<AccountEntity> findByIdIn(List<UUID> ids);

    // Поиск по строке
    @Query("SELECT a FROM AccountEntity a WHERE " +
            "LOWER(a.email) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(a.firstName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(a.lastName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(a.city) LIKE LOWER(CONCAT('%', :query, '%'))")
    List<AccountEntity> findByQuery(@Param("query") String query);

    // Поиск по фильтру
    @Query(value = "SELECT * FROM accounts a WHERE " +
            "(COALESCE(:ids, NULL) IS NULL OR a.id IN (:ids)) AND " +
            "(:email IS NULL OR LOWER(a.email) LIKE LOWER(CONCAT('%', :email, '%'))) AND " +
            "(:author IS NULL OR LOWER(a.first_name) LIKE LOWER(CONCAT('%', :author, '%')) OR LOWER(a.last_name) LIKE LOWER(CONCAT('%', :author, '%'))) AND " +
            "(:firstName IS NULL OR LOWER(a.first_name) LIKE LOWER(CONCAT('%', :firstName, '%'))) AND " +
            "(:lastName IS NULL OR LOWER(a.last_name) LIKE LOWER(CONCAT('%', :lastName, '%'))) AND " +
            "(:city IS NULL OR LOWER(a.city) LIKE LOWER(CONCAT('%', :city, '%'))) AND " +
            "(:country IS NULL OR LOWER(a.country) LIKE LOWER(CONCAT('%', :country, '%'))) AND " +
            "(:isBlocked IS NULL OR a.is_blocked = :isBlocked) AND " +
            "(:isDeleted IS NULL OR a.is_deleted = :isDeleted) AND " +
            "(:birthDateFrom IS NULL OR a.birth_date >= :birthDateFrom) AND " +
            "(:birthDateTo IS NULL OR a.birth_date <= :birthDateTo)",
            countQuery = "SELECT count(*) FROM accounts a WHERE " +
                    "(COALESCE(:ids, NULL) IS NULL OR a.id IN (:ids)) AND " +
                    "(:email IS NULL OR LOWER(a.email) LIKE LOWER(CONCAT('%', :email, '%'))) AND " +
                    "(:author IS NULL OR LOWER(a.first_name) LIKE LOWER(CONCAT('%', :author, '%')) OR LOWER(a.last_name) LIKE LOWER(CONCAT('%', :author, '%'))) AND " +
                    "(:firstName IS NULL OR LOWER(a.first_name) LIKE LOWER(CONCAT('%', :firstName, '%'))) AND " +
                    "(:lastName IS NULL OR LOWER(a.last_name) LIKE LOWER(CONCAT('%', :lastName, '%'))) AND " +
                    "(:city IS NULL OR LOWER(a.city) LIKE LOWER(CONCAT('%', :city, '%'))) AND " +
                    "(:country IS NULL OR LOWER(a.country) LIKE LOWER(CONCAT('%', :country, '%'))) AND " +
                    "(:isBlocked IS NULL OR a.is_blocked = :isBlocked) AND " +
                    "(:isDeleted IS NULL OR a.is_deleted = :isDeleted) AND " +
                    "(:birthDateFrom IS NULL OR a.birth_date >= :birthDateFrom) AND " +
                    "(:birthDateTo IS NULL OR a.birth_date <= :birthDateTo)",
            nativeQuery = true)
    Page<AccountEntity> searchByFilter(
            @Param("ids") List<UUID> ids,
            @Param("email") String email,
            @Param("author") String author,
            @Param("firstName") String firstName,
            @Param("lastName") String lastName,
            @Param("city") String city,
            @Param("country") String country,
            @Param("isBlocked") Boolean isBlocked,
            @Param("isDeleted") Boolean isDeleted,
            @Param("birthDateFrom") LocalDateTime birthDateFrom,
            @Param("birthDateTo") LocalDateTime birthDateTo,
            Pageable pageable
    );

    // Получить все ID
    @Query("SELECT a.id FROM AccountEntity a")
    List<UUID> findAllIds();
}
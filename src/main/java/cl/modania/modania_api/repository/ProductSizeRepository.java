package cl.modania.modania_api.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import cl.modania.modania_api.entity.ProductSize;
import jakarta.persistence.LockModeType;

public interface ProductSizeRepository extends JpaRepository<ProductSize, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ps FROM ProductSize ps JOIN FETCH ps.product WHERE ps.id = :id")
    Optional<ProductSize> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT ps FROM ProductSize ps JOIN FETCH ps.product WHERE ps.product.id = :productId AND LOWER(ps.sizeName) = LOWER(:sizeName)")
    Optional<ProductSize> findByProductIdAndSizeNameForUpdate(
            @Param("productId") Long productId,
            @Param("sizeName") String sizeName);
}
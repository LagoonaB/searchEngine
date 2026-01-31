package searchengine.domain.repository;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import searchengine.domain.model.PageEntity;

import java.util.Optional;

public interface PageRepository extends JpaRepository<PageEntity, Long> {

    @Query("""
        select count(p)
          from PageEntity p
         where p.siteEntity.id = :siteId
    """)
    long countBySite_Id(@Param("siteId") long siteId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("""
        delete from PageEntity p
         where p.siteEntity.id = :siteId
    """)
    int deleteBySiteId(@Param("siteId") long siteId);

    @Query("""
        select p
          from PageEntity p
         where p.siteEntity.id = :siteId
           and p.path = :path
    """)
    Optional<PageEntity> findBySite_IdAndPath(@Param("siteId") long siteId,
                                              @Param("path") String path);
}

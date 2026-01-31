package searchengine.domain.repository;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import searchengine.domain.model.IndexEntity;
import searchengine.search.rank.PageRelevanceRow;

import java.util.List;

public interface IndexRepository extends JpaRepository<IndexEntity, Long> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("""
        delete from IndexEntity si
         where si.pageEntity.siteEntity.id = :siteId
    """)
    int deleteBySiteId(@Param("siteId") long siteId);

    @Query("""
           select si.pageEntity.id
             from IndexEntity si
            where si.pageEntity.siteEntity.id = :siteId
              and si.lemmaEntity.id = :lemmaId
           """)
    List<Long> findPageIdsBySiteAndLemma(@Param("siteId") Long siteId,
                                         @Param("lemmaId") Long lemmaId);

    @Query("""
           select si.pageEntity.id
             from IndexEntity si
            where si.pageEntity.siteEntity.id = :siteId
              and si.lemmaEntity.id = :lemmaId
              and si.pageEntity.id in :pageIds
           """)
    List<Long> findPageIdsBySiteAndLemmaWithinPages(@Param("siteId") Long siteId,
                                                    @Param("lemmaId") Long lemmaId,
                                                    @Param("pageIds") List<Long> pageIds);

    @Query("""
           select si.pageEntity.id as pageId,
                  sum(si.rankValue) as absRelevance
             from IndexEntity si
            where si.pageEntity.siteEntity.id = :siteId
              and si.pageEntity.id in :pageIds
              and si.lemmaEntity.id in :lemmaIds
            group by si.pageEntity.id
           """)
    List<PageRelevanceRow> calculateAbsRelevance(@Param("siteId") long siteId,
                                                 @Param("pageIds") List<Long> pageIds,
                                                 @Param("lemmaIds") List<Long> lemmaIds);

    void deleteAllByPageEntity_Id(Long pageId);

    List<IndexEntity> findAllByPageEntity_Id(Long pageId);
}

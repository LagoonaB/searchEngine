package searchengine.domain.repository;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import searchengine.domain.model.LemmaEntity;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LemmaRepository extends JpaRepository<LemmaEntity, Long> {

    @Query("""
        select l
          from LemmaEntity l
         where l.siteEntity.id = :siteId
           and l.lemma in :lemmaTexts
    """)
    List<LemmaEntity> findAllBySite_IdAndLemmaIn(@Param("siteId") long siteId,
                                                 @Param("lemmaTexts") Collection<String> lemmaTexts);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("""
        delete from LemmaEntity l
         where l.siteEntity.id = :siteId
    """)
    int deleteBySiteId(@Param("siteId") long siteId);


    @Query("""
        select count(l)
          from LemmaEntity l
         where l.siteEntity.id = :siteId
    """)
    long countBySite_Id(@Param("siteId") long siteId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("""
        update LemmaEntity l
           set l.frequency = l.frequency - 1
         where l.id in :lemmaIds
    """)
    int decrementFrequency(@Param("lemmaIds") Collection<Long> lemmaIds);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("""
        delete from LemmaEntity l
         where l.siteEntity.id = :siteId
           and l.frequency <= 0
    """)
    int deleteZeroFrequencyBySite(@Param("siteId") long siteId);

    @Query("""
        select l
          from LemmaEntity l
         where l.siteEntity.id = :siteId
           and l.lemma = :lemmaText
    """)
    Optional<LemmaEntity> findBySite_IdAndLemma(@Param("siteId") long siteId,
                                                @Param("lemmaText") String lemmaText);
}

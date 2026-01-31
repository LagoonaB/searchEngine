package searchengine.domain.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Entity
@Getter
@Setter
@Table(
        name = "lemmas",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_lemma_site",
                columnNames = {"site_id", "lemma"}
        ),
        indexes = {
                @Index(name = "idx_lemma_text", columnList = "lemma"),
                @Index(name = "idx_lemma_site", columnList = "site_id")
        }
)
public class LemmaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "lemma", nullable = false, length = 255)
    private String lemma;

    @Column(name = "frequency", nullable = false)
    private int frequency;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "site_id", nullable = false)
    private SiteEntity siteEntity;

    @OneToMany(mappedBy = "lemmaEntity", fetch = FetchType.LAZY)
    private List<IndexEntity> indexEntityList;
}


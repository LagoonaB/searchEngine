package searchengine.domain.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(
        name = "indexes",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_index_page_lemma",
                columnNames = {"page_id", "lemma_id"}
        ),
        indexes = {
                @Index(name = "idx_index_page", columnList = "page_id"),
                @Index(name = "idx_index_lemma", columnList = "lemma_id")
        }
)
public class IndexEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lemma_id", nullable = false)
    private LemmaEntity lemmaEntity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "page_id", nullable = false)
    private PageEntity pageEntity;

    @Column(name = "rank_value", nullable = false)
    private Float rankValue;
}


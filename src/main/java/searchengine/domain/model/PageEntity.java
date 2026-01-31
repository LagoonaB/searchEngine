package searchengine.domain.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Entity
@Getter
@Setter
@Table(
        name = "pages",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_page_site_path",
                columnNames = {"site_id", "path"}
        ),
        indexes = @Index(name = "idx_page_path", columnList = "path")
)
public class PageEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "path", nullable = false, length = 512)
    private String path;

    @Column(name = "code", nullable = false)
    private Integer code;

    @Column(name = "content", nullable = false, columnDefinition = "MEDIUMTEXT")
    private String content;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "site_id", nullable = false)
    private SiteEntity siteEntity;

    @OneToMany(mappedBy = "pageEntity", fetch = FetchType.LAZY)
    private List<IndexEntity> indexEntityList;
}


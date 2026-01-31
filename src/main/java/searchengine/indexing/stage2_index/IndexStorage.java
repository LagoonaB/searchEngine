package searchengine.indexing.stage2_index;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSourceUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import searchengine.indexing.stage2_index.dto.LemmaDto;
import searchengine.indexing.stage2_index.dto.PageRow;
import searchengine.indexing.stage2_index.dto.SearchIndexDto;

import java.util.*;

@Service
@RequiredArgsConstructor
public class IndexStorage {

    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedJdbc;


    public List<PageRow> getNextPages(long siteId, long lastId, int limit) {
        String sql = """
            SELECT id, content, code
            FROM pages
            WHERE site_id = ?
              AND id > ?
              AND content IS NOT NULL
              AND content != ''
            ORDER BY id
            LIMIT ?
            """;

        return jdbcTemplate.query(
                sql,
                (rs, i) -> new PageRow(
                        rs.getLong("id"),
                        rs.getString("content"),
                        rs.getInt("code")
                ),
                siteId, lastId, limit
        );
    }

    @Transactional
    public void indexPage(long siteId, long pageId, Map<String, Integer> lemmaToCount) {
        if (lemmaToCount == null || lemmaToCount.isEmpty()) return;

        // 1) upsert lemmas + frequency
        List<LemmaDto> lemmaBatch = lemmaToCount.keySet().stream()
                .map(lemma -> new LemmaDto(siteId, lemma))
                .toList();

        String lemmaSql = """
            INSERT INTO lemmas (site_id, lemma, frequency)
            VALUES (:siteId, :lemma, 1)
            ON DUPLICATE KEY UPDATE frequency = frequency + 1
            """;

        namedJdbc.batchUpdate(lemmaSql, SqlParameterSourceUtils.createBatch(lemmaBatch));

        // 2) load lemma ids
        List<String> lemmaStrings = lemmaBatch.stream()
                .map(LemmaDto::lemma)
                .toList();

        String getLemmaIds = """
            SELECT id, lemma
            FROM lemmas
            WHERE site_id = :siteId
              AND lemma IN (:lemmas)
            """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("siteId", siteId)
                .addValue("lemmas", lemmaStrings);

        Map<String, Long> lemmaIds = namedJdbc.query(getLemmaIds, params, rs -> {
            Map<String, Long> map = new HashMap<>(lemmaStrings.size() * 2);
            while (rs.next()) {
                map.put(rs.getString("lemma"), rs.getLong("id"));
            }
            return map;
        });

        if (lemmaIds.isEmpty()) return;

        // 3) upsert indexes for this page
        List<SearchIndexDto> indexBatch = new ArrayList<>(lemmaIds.size());
        for (var e : lemmaIds.entrySet()) {
            Integer count = lemmaToCount.get(e.getKey());
            if (count == null) continue;

            indexBatch.add(new SearchIndexDto(
                    pageId,
                    e.getValue(),
                    count.floatValue()
            ));
        }

        if (indexBatch.isEmpty()) return;

        String indexSql = """
            INSERT INTO indexes (page_id, lemma_id, rank_value)
            VALUES (:pageId, :lemmaId, :rankValue)
            ON DUPLICATE KEY UPDATE rank_value = :rankValue
            """;

        namedJdbc.batchUpdate(indexSql, SqlParameterSourceUtils.createBatch(indexBatch));
    }
}

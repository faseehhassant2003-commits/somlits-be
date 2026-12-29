package so.molfr.somlits.id.infra;

import so.molfr.somlits.id.domain.IdKind;
import so.molfr.somlits.id.domain.IdStore;
import so.molfr.somlits.id.domain.IssuedId;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.Optional;
@Repository
public class JdbcIdStore implements IdStore {
    private final JdbcClient jdbcClient;

    public JdbcIdStore(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public boolean saveIssued(IssuedId issuedId) {
        return jdbcClient.sql("""
            INSERT INTO identity.id_issued
                (id_value, id_type, scope, seq, request_key, issued_by)
            VALUES
                (:value, :type, :scope, :seq, :requestKey, :issuedBy)
            ON CONFLICT (request_key) DO NOTHING
            """)
                .param("value", issuedId.value())
                .param("type", issuedId.kind().name())
                .param("scope", issuedId.scope())
                .param("seq", issuedId.sequence())
                .param("requestKey", issuedId.requestKey())
                .param("issuedBy", issuedId.issuedBy())
                .update() == 1;
    }

    @Override
    public Optional<IssuedId> findByRequestKey(String requestKey) {
        return jdbcClient.sql("""
            SELECT id_value, id_type, scope, seq, request_key, issued_by
            FROM identity.id_issued
            WHERE request_key = :requestKey
            """)
                .param("requestKey", requestKey)
                .query((rs, rowNum) -> new IssuedId(
                        rs.getString("id_value"),
                        IdKind.valueOf(rs.getString("id_type")),
                        rs.getString("scope"),
                        rs.getLong("seq"),
                        rs.getString("request_key"),
                        rs.getString("issued_by")
                ))
                .optional();
    }

    @Override
    public long nextSequence(IdKind kind, String scope) {
        return jdbcClient.sql("""
            INSERT INTO identity.id_sequence (id_type, scope, last_value)
            VALUES (:type, :scope, 1)
            ON CONFLICT (id_type, scope)
            DO UPDATE SET last_value = id_sequence.last_value + 1
            RETURNING last_value
            """)
                .param("type", kind.name())
                .param("scope", scope)
                .query(Long.class)
                .single();
    }
}
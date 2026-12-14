package pathquest.store;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import pathquest.model.Score;

public class JdbcScoreStore extends ScoreStore {
    private static final String SELECT = "SELECT s.*, p.username FROM scores s JOIN players p ON s.player_id = p.player_id ";

    public JdbcScoreStore() {
        super("MySQL table scores");
    }

    @Override
    public Integer save(Score score) throws IOException {
        String sql = "INSERT INTO scores (player_id, level_no, points, coins, time_left, won, played_at) "
                + "SELECT player_id, ?, ?, ?, ?, ?, ? FROM players WHERE username = ?";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            setScore(ps, score);
            if (ps.executeUpdate() == 0) {
                throw new IOException("No player named " + score.getUsername());
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw Database.wrap(e);
        }
    }

    @Override
    public Optional<Score> findById(Integer id) throws IOException {
        return query(SELECT + "WHERE s.score_id = ?", id).stream().findFirst();
    }

    @Override
    public List<Score> findAll() throws IOException {
        return query(SELECT + "ORDER BY s.score_id", null);
    }

    @Override
    public void update(Integer id, Score score) throws IOException {
        String sql = "UPDATE scores SET level_no = ?, points = ?, coins = ?, time_left = ?, won = ?, played_at = ?, "
                + "player_id = (SELECT player_id FROM players WHERE username = ?) WHERE score_id = ?";
        try (Connection con = Database.connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            setScore(ps, score);
            ps.setInt(8, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Database.wrap(e);
        }
    }

    @Override
    public void delete(Integer id) throws IOException {
        execute("DELETE FROM scores WHERE score_id = ?", String.valueOf(id));
    }

    @Override
    public void deleteAllOf(String username) throws IOException {
        execute("DELETE FROM scores WHERE player_id IN (SELECT player_id FROM players WHERE username = ?)", username);
    }

    private static void setScore(PreparedStatement ps, Score s) throws SQLException {
        ps.setInt(1, s.getLevelNo());
        ps.setInt(2, s.getPoints());
        ps.setInt(3, s.getCoins());
        ps.setInt(4, s.getTimeLeft());
        ps.setBoolean(5, s.isWon());
        ps.setTimestamp(6, Timestamp.valueOf(s.getPlayedAt()));
        ps.setString(7, s.getUsername());
    }

    private void execute(String sql, String value) throws IOException {
        try (Connection con = Database.connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, value);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Database.wrap(e);
        }
    }

    private List<Score> query(String sql, Integer id) throws IOException {
        List<Score> scores = new ArrayList<>();
        try (Connection con = Database.connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            if (id != null) {
                ps.setInt(1, id);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    scores.add(new Score(rs.getString("username"), rs.getInt("level_no"), rs.getInt("points"),
                            rs.getInt("coins"), rs.getInt("time_left"), rs.getBoolean("won"),
                            rs.getTimestamp("played_at").toLocalDateTime()));
                }
            }
        } catch (SQLException e) {
            throw Database.wrap(e);
        }
        return scores;
    }
}

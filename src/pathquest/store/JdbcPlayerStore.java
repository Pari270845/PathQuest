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
import pathquest.model.Player;

public class JdbcPlayerStore extends PlayerStore {
    public JdbcPlayerStore() {
        super("MySQL table players");
    }

    @Override
    public Integer save(Player player) throws IOException {
        String sql = "INSERT INTO players (username, pin, created_at) VALUES (?, ?, ?)";
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, player.getUsername());
            ps.setString(2, player.getPin());
            ps.setTimestamp(3, Timestamp.valueOf(player.getCreatedAt()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                player.setPlayerId(keys.getInt(1));
                return player.getPlayerId();
            }
        } catch (SQLException e) {
            throw Database.wrap(e);
        }
    }

    @Override
    public Optional<Player> findById(Integer id) throws IOException {
        List<Player> found = query("SELECT * FROM players WHERE player_id = ?", id);
        return found.stream().findFirst();
    }

    @Override
    public List<Player> findAll() throws IOException {
        return query("SELECT * FROM players ORDER BY player_id", null);
    }

    @Override
    public void update(Integer id, Player player) throws IOException {
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement("UPDATE players SET username = ?, pin = ? WHERE player_id = ?")) {
            ps.setString(1, player.getUsername());
            ps.setString(2, player.getPin());
            ps.setInt(3, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Database.wrap(e);
        }
    }

    @Override
    public void delete(Integer id) throws IOException {
        try (Connection con = Database.connect();
             PreparedStatement ps = con.prepareStatement("DELETE FROM players WHERE player_id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Database.wrap(e);
        }
    }

    private List<Player> query(String sql, Integer id) throws IOException {
        List<Player> players = new ArrayList<>();
        try (Connection con = Database.connect(); PreparedStatement ps = con.prepareStatement(sql)) {
            if (id != null) {
                ps.setInt(1, id);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Player p = new Player(0, 0);
                    p.setPlayerId(rs.getInt("player_id"));
                    p.setUsername(rs.getString("username"));
                    p.setPin(rs.getString("pin"));
                    p.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    players.add(p);
                }
            }
        } catch (SQLException e) {
            throw Database.wrap(e);
        }
        return players;
    }
}

package core.uid;

import org.jdbi.v3.core.argument.Argument;
import org.jdbi.v3.core.statement.StatementContext;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Objects;
import java.util.UUID;

public class Uid implements Argument {
    private final UUID value;

    public Uid(UUID value) {
        this.value = value;
    }

    public UUID getValue() {
        return value;
    }

    @Override
    public String toString() {
        return value.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Uid uid)) return false;
        return Objects.equals(value, uid.value);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(value);
    }

    @Override
    public void apply(int position, PreparedStatement statement, StatementContext ctx) throws SQLException {
        statement.setObject(position, value);
    }

    public <T extends Uid> T as(Class<T> childClass) {
        try {
            return childClass.getDeclaredConstructor(UUID.class).newInstance(this.getValue());
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException(
            """
            %s must have a constructor taking UUID.
            Fix: add %s(UUID value) to %s
            """
            .formatted(childClass.getName(), childClass.getName(), childClass.getName()));
        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to convert %s to %s".formatted(Uid.class.getName(), childClass.getName()), e);
        }
    }
}

import java.util.List;

/** Generic CRUD contract (Delete/Read/count), bounded to items that have an id. */
public interface Repository<T extends Identifiable> {
    List<T> findAll();
    int deleteByIds(List<Integer> ids);
    int deleteAll();

    default int count() {
        return findAll().size();
    }
}

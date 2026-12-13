package ma.enset.accounts.query.repositories;

import ma.enset.accounts.query.entities.Account;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, String> {
}
package ma.mundiapolis.creditservice.repository;
import ma.mundiapolis.creditservice.entities.Credit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CreditRepository extends JpaRepository<Credit,Long>{
}

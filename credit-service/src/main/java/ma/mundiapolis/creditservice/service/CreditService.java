package ma.mundiapolis.creditservice.service;
import lombok.AllArgsConstructor;
import ma.mundiapolis.creditservice.entities.Credit;
import ma.mundiapolis.creditservice.repository.CreditRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@AllArgsConstructor // Utiliser cette annotation au lieu de cree un constructeur parametrer
public class CreditService {
    private CreditRepository creditRepository;

    public Credit saveCredit(Credit credit) {
        return creditRepository.save(credit);
    }

    public List<Credit> getAllCredits() {
        return creditRepository.findAll();
    }

    public Credit getCreditById(Long id){
        return creditRepository.findById(id).orElseThrow(() -> new RuntimeException("Credit not found"));
    }

    public  void deleteClient(Long id){
        creditRepository.deleteById(id);
    }

    public Credit updateCredit(Long id, Credit credit) {
        Credit existingCredit = getCreditById(id);

        existingCredit.setCustomerId(credit.getCustomerId());
        existingCredit.setAmount(credit.getAmount());
        existingCredit.setDuration(credit.getDuration());
        existingCredit.setType(credit.getType());
        existingCredit.setStatus(credit.getStatus());

        return creditRepository.save(existingCredit);
    }
}

package org.mundiapolis.customerservice.controllers;
import org.mundiapolis.customerservice.entities.Customer;
import org.mundiapolis.customerservice.repository.CustomerRepository;
import org.mundiapolis.customerservice.service.CustomerService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class CustomerRestController {
    private CustomerService customerService;
    public CustomerRestController(CustomerService customerService){
        this.customerService = customerService;
    }
    @GetMapping("/customers")
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<Customer> getAllCustomers(){
        return customerService.getAllCustomers();
    }
    // SERVICE : appel OpenFeign de ebank-service. Un client ne voit que sa propre fiche.
    @GetMapping("/customers/{id}")
    @PreAuthorize("hasAnyRole('CONSEILLER', 'SERVICE') or authentication.token.claims['customer_id'] == #id")
    public Customer findCustomerById(@PathVariable Long id){
        return customerService.findCustomerById(id);
    }
    @PostMapping("/customers")
    @PreAuthorize("hasRole('CONSEILLER')")
    public Customer saveCustomer(@RequestBody Customer customer){
        return customerService.saveCustomer(customer);
    }
}

//: guru.ddd.hexagonal.domain.model.DomainToAdapter.java

package guru.ddd.hexagonal.domain.model;


import guru.ddd.hexagonal.port.adapter.InMemoryModelRepository;


public class DomainToAdapter {

    private final InMemoryModelRepository modelRepository;

    public DomainToAdapter(InMemoryModelRepository modelRepository) {
        this.modelRepository = modelRepository;
    }

}

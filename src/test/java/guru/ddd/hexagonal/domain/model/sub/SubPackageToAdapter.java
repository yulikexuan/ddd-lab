//: guru.ddd.hexagonal.domain.model.sub.SubPackageToAdapter.java

package guru.ddd.hexagonal.domain.model.sub;


import guru.ddd.hexagonal.port.adapter.InMemoryModelRepository;


public class SubPackageToAdapter {

    private final InMemoryModelRepository modelRepository;

    public SubPackageToAdapter(InMemoryModelRepository modelRepository) {
        this.modelRepository = modelRepository;
    }

}

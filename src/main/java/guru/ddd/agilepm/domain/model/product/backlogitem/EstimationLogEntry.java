//: guru.ddd.agilepm.domain.model.product.backlogitem.EstimationLogEntry.java

package guru.ddd.agilepm.domain.model.product.backlogitem;


import org.jmolecules.ddd.types.Entity;


class EstimationLogEntry implements
        Entity<BacklogItem, EstimationLogEntry.EstimationLogEntryId> {

    private EstimationLogEntry.EstimationLogEntryId id;

    @Override
    public EstimationLogEntryId getId() {
        return id;
    }

    static record EstimationLogEntryId(String code) {}
}
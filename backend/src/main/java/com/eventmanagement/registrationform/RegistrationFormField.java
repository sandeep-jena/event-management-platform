package com.eventmanagement.registrationform;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "registration_form_fields")
public class RegistrationFormField {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 64)
    private String fieldId;
    @Column(nullable = false)
    private String label;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FieldType fieldType;
    private boolean required;
    private int displayOrder;
    @ElementCollection
    @CollectionTable(name = "registration_field_options", joinColumns = @JoinColumn(name = "field_id"))
    @OrderColumn(name = "option_order")
    @Column(name = "option_value", nullable = false)
    private List<String> options = new ArrayList<>();

    protected RegistrationFormField() {}

    public RegistrationFormField(RegistrationFormConfiguration.Field field) {
        fieldId = field.id();
        label = field.label();
        fieldType = field.fieldType();
        required = field.required();
        displayOrder = field.displayOrder();
        options.addAll(field.options());
    }

    public RegistrationFormConfiguration.Field toResponse() {
        return new RegistrationFormConfiguration.Field(fieldId, label, fieldType, required, displayOrder,
            List.copyOf(options));
    }
}

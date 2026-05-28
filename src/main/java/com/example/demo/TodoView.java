package com.example.demo;

import java.util.List;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.signals.Signal;
import com.vaadin.flow.signals.local.ValueSignal;

@Route("")
public class TodoView extends VerticalLayout {
    private final ValueSignal<String> taskSignal = new ValueSignal<>("");

    public TodoView(TodoService service) {
        var todos = service.getTodos();

        TextField taskField = new TextField("Enter task");
        taskField.bindValue(taskSignal, taskSignal::set);
        taskField.setValueChangeMode(ValueChangeMode.EAGER);

        Button addButton = new Button("Add todo");
        addButton.addClickListener(click -> {
            Todo todo = new Todo();
            todo.setTask(taskSignal.peek());

            taskSignal.set("");

            service.save(todo);
        });
        addButton.addClickShortcut(Key.ENTER).listenOn(taskField);
        addButton.bindEnabled(() -> !taskSignal.get().isBlank());

        HorizontalLayout addLayout = new HorizontalLayout(taskField, addButton);
        addLayout.setAlignItems(Alignment.BASELINE);

        VerticalLayout todosLayout = new VerticalLayout();
        todosLayout.bindChildren(todos, todoSignal -> {
            Signal<Boolean> doneSignal = todoSignal.map(Todo::isDone);

            Checkbox doneBox = new Checkbox();
            doneBox.bindValue(doneSignal, done -> {
                Todo todo = todoSignal.peek();
                todo.setDone(done);
                service.save(todo);
            });

            Span taskSpan = new Span(todoSignal.map(Todo::getTask));
            taskSpan.getStyle().bind("text-decoration", () -> doneSignal.get() ? "line-through" : "null");

            Button removeButton = new Button(VaadinIcon.TRASH.create(), click -> {
                service.remove(todoSignal.peek());
            });
            removeButton.addThemeVariants(ButtonVariant.SMALL, ButtonVariant.TERTIARY);

            HorizontalLayout layout = new HorizontalLayout(doneBox, taskSpan, removeButton);
            layout.setAlignItems(Alignment.BASELINE);
            return layout;
        });

        Span summary = new Span(() -> "Remaining tasks: "
                + todos.get().stream().map(Signal::get).filter(todo -> !todo.isDone()).count());
        summary.bindVisible(Signal.not(todos.map(List::isEmpty)));

        add(addLayout, todosLayout, summary);
    }
}

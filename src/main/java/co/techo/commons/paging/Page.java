package co.techo.commons.paging;

import java.util.List;
import java.util.function.Function;

public record Page<T>(List<T> items, int page, int size, long total) {

    public Page {
        items = List.copyOf(items);
        if (page < PageRequest.DEFAULT_PAGE || size < PageRequest.MIN_SIZE || size > PageRequest.MAX_SIZE) {
            throw new IllegalArgumentException("La página o el tamaño están fuera de rango");
        }
        if (items.size() > size) {
            throw new IllegalArgumentException("Hay más elementos que el tamaño de la página");
        }
        if (total < 0) {
            throw new IllegalArgumentException("El total no puede ser negativo");
        }
    }

    public static <T> Page<T> of(List<T> items, PageRequest request, long total) {
        return new Page<>(items, request.page(), request.size(), total);
    }

    public <R> Page<R> map(Function<? super T, ? extends R> mapper) {
        List<R> mappedItems = items.stream().<R>map(mapper).toList();
        return new Page<>(mappedItems, page, size, total);
    }
}

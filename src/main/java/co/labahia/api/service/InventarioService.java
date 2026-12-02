package co.labahia.api.service;

import co.labahia.api.dto.InsumoDtos.AjusteInventarioRequest;
import co.labahia.api.dto.InsumoDtos.EntradaInventarioRequest;
import co.labahia.api.dto.InsumoDtos.InsumoResponse;
import co.labahia.api.dto.InsumoDtos.MovimientoResponse;
import java.util.List;

/** Todo lo que cambia el stock pasa por aquí y deja un movimiento en el kardex (RN-07). */
public interface InventarioService {

    InsumoResponse registrarEntrada(Long insumoId, EntradaInventarioRequest request);

    InsumoResponse ajustarPorConteo(Long insumoId, AjusteInventarioRequest request);

    List<MovimientoResponse> kardex(Long insumoId);

    List<InsumoResponse> alertasStockBajo();
}

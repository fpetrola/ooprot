# R-09 — Estados del pedido

Un pedido cobrado pasa por pendiente, pagado, enviado y entregado. No toda transición vale: un pedido no se puede
enviar si no está pagado ni entregar si no fue enviado, y un pedido entregado no cambia más. Un pedido pendiente se
puede cancelar.

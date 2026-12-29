# Create: Aviate compatibility

Tested against the supplied Create: Aviate 0.1.0-beta JAR, Minecraft 1.21.1 and Sable 2.0.6.
Aviate is optional. Its mixins are selected only when `create_aviate` is installed;
no Aviate classes or JARs are bundled in AeroWorks.

* Kinetic failure state is created on first access, including calls made by
  SmartBlockEntity superclass constructors. It cannot be overwritten by later
  field initializers. This fixes placing Aviate propeller mounts.
* Aviate reinforced wings receive AeroWorks' shared relative wind and turbulence,
  angular velocity, nested transform and pressure coefficient. Their native
  airfoil, planform, camber and blade calculations run once. Ordinary sails retain
  AeroWorks' conservative solver. AeroWorks' generic stall law and soft caps do
  not replace Aviate's specialised airfoil model; use Aviate's wing settings for it.
* Both custom wing branches read Sable's shared air pressure, so AeroWorks'
  smooth configurable atmosphere applies to their lift and drag.
* `create_aviate:propeller_mount` uses its own altitude profile in `[propellers.aviate]`.
  Above Y256, the additional thrust multiplier follows a smooth curve with a
  384-block scale. The standard atmosphere and Sable's airflow factor also apply.
* If a propeller mount is added to the existing failure configuration, its
  overridden thrust method now stops immediately on failure. Failure chances,
  occupied-ship restriction, smoke and wrench repair retain their existing rules.
  No new blocks are added to the default failure list.
* AeroWorks 1.0.9 uses Aviate's reciprocal endpoint lookup for cutting and
  brushing hoses. A cut clears both ports even when Sable has moved an endpoint.
  The cursor, highlight and server hit check use the projected hose coordinates.
* Changes to hoses on virtual connectors are synchronized and saved. Ports whose
  peer stays missing in a loaded chunk for two seconds are freed without
  dropping a second copy of the hose. Unloaded endpoints keep their links.

The second supplied crash is an incompatible Create Better FPS 1.1.5 call into
Sodium's vertex API while rendering a Simulated plunger item. It is intentionally
left unchanged; no rendering, Better FPS or Sodium workaround is included.

`./gradlew check` includes executable constructor-order and native force dispatch
regressions. To recheck the integration targets against a locally installed Aviate
JAR without redistributing it:

```sh
python3 scripts/check_aviate_hooks.py /path/to/create_aviate-0.1.0-beta.jar
```

These are automated checks, not a substitute for in-game testing. Check propeller
placement, engine startup (with the Better FPS mismatch resolved), wing modules,
high-altitude thrust and the same world without Aviate.

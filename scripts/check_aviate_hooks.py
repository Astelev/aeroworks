"""Audit the optional Aviate JAR supplied by the user; no redistribution or installation required.

Usage: python3 scripts/check_aviate_hooks.py /path/to/create_aviate-0.1.0-beta.jar
"""
from pathlib import Path
import hashlib
import json
import re
import shutil
import subprocess
import sys
import zipfile

root = Path(__file__).resolve().parents[1]
jar = Path(sys.argv[1])
javap = [shutil.which('javap')] if shutil.which('javap') else [
    'java', '-m', 'jdk.jdeps/com.sun.tools.javap.Main']

def inspect(cls):
    return subprocess.run(javap + ['-p', '-c', '-s', '-classpath', str(jar), cls],
                          check=True, capture_output=True, text=True).stdout

def method(code, name):
    return next(s for s in re.split(r'\n(?=  (?:public|private|protected|static))', code)
                if name + '(' in s.split('Code:')[0])

with zipfile.ZipFile(jar) as z:
    assert 'modId="create_aviate"' in z.read('META-INF/neoforge.mods.toml').decode().replace(' ', '')
    assert 'assets/create_aviate/blockstates/propeller_mount.json' in z.namelist()
    assert 'assets/create_aviate/blockstates/large_propeller_hub.json' in z.namelist()
propeller = inspect('com.cappe.aviate.content.PropellerMountBlockEntity')
assert 'BasePropellerBlockEntity' in propeller.split('{')[0]
assert 'getSpeed:()F' in method(propeller, 'getBlockDirection'), 'Constructor-time virtual speed access changed'
scaled = method(propeller, 'getScaledThrust')
assert 'descriptor: ()D' in scaled and 'getCurrentAirPressure:()D' in scaled
assert 'public double getCurrentAirPressure(' not in propeller, 'Inherited atmosphere hook is no longer sufficient'
wing = inspect('com.cappe.aviate.content.ReinforcedWingBlock')
lift = method(wing, 'sable$contributeLiftAndDrag')
for branch in ('airfoilLift:', 'bladeLift:', 'cambered:', 'planformShare:'):
    assert branch in lift, branch
for branch in ('airfoilLift', 'bladeLift'):
    assert 'DimensionPhysicsData.getAirPressure:' in method(wing, branch), branch
for name in ('AircraftEngineBlockEntity', 'TurbopropEngineBlockEntity'):
    code = inspect('com.cappe.aviate.content.' + name)
    assert 'extends com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity' in code.split('{')[0]
    assert 'public float getSpeed(' not in code, 'Constructor-safe kinetic hook must remain inherited'
tag = json.loads((root / 'src/main/resources/data/aste_aeroworks/tags/block/altitude_sensitive_propellers.json').read_text())
assert {'id': 'create_aviate:propeller_mount', 'required': False} in tag['values']
assert {'id': 'create_aviate:large_propeller_hub', 'required': False} in tag['values']
mixins = json.loads((root / 'src/main/resources/aeroworks.mixins.json').read_text())
assert all('aviate.' + name in mixins['mixins'] for name in (
    'AviateWingMixin', 'AviatePropellerFailureMixin', 'AviateHoseConnectorMixin', 'AviateVirtualHosesMixin',
))
assert all('aviate.' + name in mixins['client'] for name in ('AviateHoseCuttingMixin', 'AviateHoseOverlayMixin'))

connector = inspect('com.cappe.aviate.content.HoseConnectorBlockEntity')
detach = method(connector, 'detach')
assert detach.count('VirtualHoseConnectors.findEnd:') == 1
assert detach.index('aastore') < detach.index('VirtualHoseConnectors.findEnd:')
assert method(connector, 'brushHose').count('VirtualHoseConnectors.findEnd:') == 1
ray = method(connector, 'rayHitsHose')
assert ray.count('VirtualHoseConnectors.findEnd:') == 1
assert ray.count('HoseGeometry.worldPort:') == 2
assert ray.count('Player.getEyePosition:()') == ray.count('Player.getViewVector:(F)') == 1
assert method(connector, 'tickLink').count('VirtualHoseConnectors.findLinked:') == 1
assert 'sendData:()V' in method(connector, 'syncLink')

virtual = inspect('com.cappe.aviate.content.VirtualHoseConnectors')
tick = method(virtual, 'onLevelTick')
assert tick.count('VirtualHoseConnectors$Index.remove:') == 1
assert 'disconnectAll:(Z)V' in tick
assert 'VirtualHoseConnectors$Data.save:' in method(virtual, 'snapshot')
assert 'HoseConnectorBlockEntity.importVirtual:' in method(virtual, 'restore')
assert 'PacketDistributor.sendToPlayersInDimension:' in method(virtual, 'sync')
cutting = method(inspect('com.cappe.aviate.client.HoseCuttingInteraction'), 'onInteraction')
overlay = method(inspect('com.cappe.aviate.client.HosePortOverlay'), 'onRenderLevel')
assert cutting.count('LocalPlayer.getEyePosition:()') == cutting.count('LocalPlayer.getViewVector:(F)') == 1
assert overlay.count('LocalPlayer.getEyePosition:(F)') == 2
assert overlay.count('LocalPlayer.getViewVector:(F)') == 3

print('Aviate contracts verified: constructor RPM, overridden thrust, inherited pressure, native airfoil/blade branches and engine inheritance')
print('Hose contracts verified: reciprocal detach, tool rays, orphan detection, virtual snapshot and restoration')
print('Audited JAR SHA-256:', hashlib.sha256(jar.read_bytes()).hexdigest())

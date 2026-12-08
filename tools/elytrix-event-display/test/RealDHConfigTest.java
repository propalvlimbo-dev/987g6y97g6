import org.spongepowered.configurate.yaml.YamlConfigurationLoader;
import org.spongepowered.configurate.serialize.TypeSerializerCollection;
import eu.decentsoftware.holograms.display.config.dto.*;
import eu.decentsoftware.holograms.display.config.serializer.*;
import eu.decentsoftware.holograms.display.attribute.value.*;
import eu.decentsoftware.holograms.display.attribute.value.primitives.*;
import eu.decentsoftware.holograms.display.attribute.value.color.*;
import eu.decentsoftware.holograms.display.attribute.value.display.*;
import eu.decentsoftware.holograms.platform.api.data.*;
import java.nio.file.*;
public class RealDHConfigTest {public static void main(String[] args)throws Exception{
 AttributeValueTypeRegistry r=new AttributeValueTypeRegistry();r.register(new BooleanValueType());r.register(new IntegerValueType());r.register(new Vector3fValueType());r.register(new RgbaValueType());r.register(new BillboardConstraintsValueType());
 var serializers=TypeSerializerCollection.builder().register(ConfigAttribute.class,new ConfigAttributeSerializer(new AttributeValueSerializer(r))).register(DecentVector3f.class,new DisplayVector3fSerializer()).register(DecentColor.class,new DisplayColorSerializer()).build();
 for(String s:args){var node=YamlConfigurationLoader.builder().path(Path.of(s)).defaultOptions(o->o.serializers(b->b.registerAll(serializers))).build().load();ConfigDisplay cfg=node.get(ConfigDisplay.class);if(cfg==null||cfg.getPages().isEmpty()||cfg.getAttributes().size()!=7||!cfg.getLocation().getWorld().equals("world_spawn"))throw new AssertionError();for(var a:cfg.getAttributes().values())if(a.getValue()==null)throw new AssertionError("attribute not decoded");System.out.println("DecentHolograms 2.10.1 deserialized "+s+" "+cfg.getType()+" "+cfg.getPages().get(0).getLines());}
}}

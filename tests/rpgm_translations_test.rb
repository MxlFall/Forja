require "tmpdir"
require_relative "../runtime/forja_rpg_translations"
Command=Struct.new(:code,:parameters)
Page=Struct.new(:list)
Event=Struct.new(:pages)
Map=Struct.new(:display_name,:events)
Item=Struct.new(:name,:description,:note)
def check(condition,message)
  raise message unless condition
end
def sample(version)
  head=version==1 ? "Hello" : "Face"
  Map.new("Town",{1=>Event.new([Page.new([Command.new(101,[head]),Command.new(401,["Hello"]),Command.new(102,[["Yes","No"]]),Command.new(355,["Hello"])])])})
end
Dir.mktmpdir do |dir|
  patch=File.join(dir,"patch.hex")
  File.write(patch,[["Hello","Olá"],["Yes","Sim"],["Town","Vila"],["Potion","Poção"]].map{|a,b|a.unpack1("H*")+"\t"+b.unpack1("H*")+"\n"}.join)
  (1..3).each do |version|
    raw=File.join(dir,"catalog-#{version}.hex")
    ForjaRpgTranslations.install(version,patch,raw,true)
    ext=ForjaRpgTranslations::EXT.fetch(version)
    map=sample(version)
    commands=map.events[1].pages[0].list
    check(ForjaRpgTranslations.data_name("Data/Map001.#{ext}")=="Map001","map identity")
    check(ForjaRpgTranslations.data_name("Data/Scripts.#{ext}").nil?,"scripts excluded")
    check(ForjaRpgTranslations.data_name("../Data/Map001.#{ext}").nil?,"traversal")
    ForjaRpgTranslations.extract_once do |path|
      case ForjaRpgTranslations.data_name(path)
      when "MapInfos" then {1=>Object.new}
      when "Map001" then sample(version)
      when "Items" then [nil,Item.new("Potion","Restore","Potion")]
      else []
      end
    end
    lines=File.readlines(raw,chomp:true)
    check(lines.shift=="FORJA-RGSS-CATALOG-1\t#{version}\t0","catalog header")
    texts=lines.map{|s|[s].pack("H*").force_encoding("UTF-8")}
    check(texts.include?("Hello")&&texts.include?("Potion")&&!texts.include?("Face"),"catalog stock fields")
    ForjaRpgTranslations.after_load("Data/Map001.#{ext}",map)
    check(commands[0].parameters[0]==(version==1 ? "Olá" : "Face"),"generation dialogue vs face")
    check(commands[1].parameters[0]=="Olá"&&commands[2].parameters[0][0]=="Sim","dialogue choices")
    check(commands[3].parameters[0]=="Hello","script unchanged")
    check(map.display_name=="Vila","map display")
    item=Item.new("Potion","Restore","Potion")
    ForjaRpgTranslations.after_load("Data/Items.#{ext}",[nil,item])
    check(item.name=="Poção"&&item.note=="Potion","item note unchanged")
    puts "FORJA_RGSS_TRANSLATION_TEST OK generation #{version}"
  end
end

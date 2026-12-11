require_relative "../runtime/rpgm/forja_dialogue_mask_experiment"
WindowFixture = Struct.new(:visible, :disposed) do
  def disposed?; disposed; end
end
a=WindowFixture.new(true,false)
b=WindowFixture.new(false,false)
c=WindowFixture.new(true,true)
d=WindowFixture.new(true,false)
background=WindowFixture.new(true,false)
result=ForjaRgssDialogueMask.render([a,b,c,a,d,nil,Object.new]) do
  raise "message visible" if a.visible || d.visible
  raise "unrelated window changed" unless background.visible
  raise "disposed window changed" unless c.visible
  raise "originally hidden window changed" if b.visible
  :frame
end
raise "render result lost" unless result==:frame
raise "visibility not restored" unless a.visible && d.visible && !b.visible && c.visible
begin
  ForjaRgssDialogueMask.render([a,d]){raise "render failed"}
rescue RuntimeError => e
  raise unless e.message=="render failed"
end
raise "exception prevented restoration" unless a.visible && d.visible
ForjaRgssDialogueMask.render([a,d]){d.disposed=true}
raise "disposed window restored" if d.visible
raise "other window not restored" unless a.visible
puts "RGSS dialogue mask experiment: OK"
